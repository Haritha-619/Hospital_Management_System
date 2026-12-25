package com.hms.hospital_management_system.appointment;

import com.hms.hospital_management_system.doctor.Doctor;
import com.hms.hospital_management_system.doctor.DoctorRepository;
import com.hms.hospital_management_system.exception.ResourceNotFoundException;
import com.hms.hospital_management_system.patient.PatientRepository;
import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;

import jakarta.validation.constraints.*;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AppointmentService {

    private static final ZoneId HOSPITAL_ZONE =
            ZoneId.of("Asia/Colombo");

    private static final LocalTime OPEN_TIME =
            LocalTime.of(8, 0);

    private static final LocalTime CLOSE_TIME =
            LocalTime.of(17, 0);

    private static final int SLOT_MINUTES = 30;

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public AppointmentService(

            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate

    ) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // Book a new appointment

    public AppointmentResponse bookAppointment(
            AppointmentRequest request
    ) {

        String patientId = request.patientId().trim();
        String doctorId = request.doctorId().trim();

        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient");
        }

        Doctor doctor = requireBookableDoctor(doctorId);

        Instant startAt = validateSlot(
                request.appointmentAt()
        );

        Appointment appointment = new Appointment();

        appointment.book(

                patientId,
                doctorId,
                startAt,
                doctor.getConsultationFeeLkr(),

                request.reason() == null
                        ? null
                        : request.reason().trim()
        );

        return saveAppointment(appointment);
    }

    // Retrieve an appointment

    public AppointmentResponse getAppointmentById(
            String id,
            Authentication authentication
    ) {

        return AppointmentResponse.from(
                findAccessibleAppointment(id, authentication)
        );
    }

    // Retrieve appointments with optional filters

    public AppointmentPage getAllAppointments(

            String doctorId,
            String patientId,
            int page,
            int size,
            Authentication authentication

    ) {

        String ownDoctorId = getDoctorScope(authentication);

        doctorId = normalizeFilter(doctorId);
        patientId = normalizeFilter(patientId);

        if (ownDoctorId != null) {

            if (doctorId != null
                    && !ownDoctorId.equals(doctorId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Access denied."
                );
            }

            doctorId = ownDoctorId;
        }

        Pageable pageable = createPageable(page, size);

        Page<Appointment> result;

        if (doctorId != null && patientId != null) {

            result = appointmentRepository
                    .findByDoctorIdAndPatientId(
                            doctorId,
                            patientId,
                            pageable
                    );

        } else if (doctorId != null) {

            result = appointmentRepository.findByDoctorId(
                    doctorId,
                    pageable
            );

        } else if (patientId != null) {

            result = appointmentRepository.findByPatientId(
                    patientId,
                    pageable
            );

        } else {

            result = appointmentRepository.findAll(pageable);
        }

        return AppointmentPage.from(result);
    }

    // Retrieve available appointment slots

    public AvailableSlotsResponse getAvailableSlots(

            String doctorId,
            LocalDate date,
            Authentication authentication

    ) {

        String ownDoctorId = getDoctorScope(authentication);

        if (ownDoctorId != null
                && !ownDoctorId.equals(doctorId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        requireBookableDoctor(doctorId);

        if (date.isBefore(LocalDate.now(HOSPITAL_ZONE))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment date cannot be in the past."
            );
        }

        Instant dayStart = date.atStartOfDay(HOSPITAL_ZONE)
                .toInstant();

        Instant dayEnd = date.plusDays(1)
                .atStartOfDay(HOSPITAL_ZONE)
                .toInstant();

        Set<Instant> reservedSlots = appointmentRepository

                .findByDoctorIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
                        doctorId,
                        Appointment.Status.BOOKED,
                        dayStart,
                        dayEnd
                )

                .stream()
                .map(Appointment::getStartAt)
                .collect(Collectors.toSet());

        List<String> availableSlots = new ArrayList<>();

        Instant now = Instant.now();

        for (
                LocalTime time = OPEN_TIME;

                time.isBefore(CLOSE_TIME);

                time = time.plusMinutes(SLOT_MINUTES)
        ) {

            LocalDateTime localSlot =
                    LocalDateTime.of(date, time);

            Instant slot = localSlot
                    .atZone(HOSPITAL_ZONE)
                    .toInstant();

            if (slot.isAfter(now)
                    && !reservedSlots.contains(slot)) {

                availableSlots.add(localSlot.toString());
            }
        }

        return new AvailableSlotsResponse(

                doctorId,
                date.toString(),
                HOSPITAL_ZONE.getId(),
                SLOT_MINUTES,
                availableSlots
        );
    }

    // Reschedule an existing appointment

    public AppointmentResponse rescheduleAppointment(

            String id,
            RescheduleRequest request

    ) {

        Appointment appointment = findAppointment(id);

        requireBooked(appointment);

        requireFutureAppointment(appointment);

        requireBookableDoctor(appointment.getDoctorId());

        Instant newSlot = validateSlot(
                request.appointmentAt()
        );

        appointment.reschedule(newSlot);

        return saveAppointment(appointment);
    }

    // Cancel an appointment

    public AppointmentResponse cancelAppointment(String id) {

        Appointment appointment = findAppointment(id);

        requireBooked(appointment);

        requireFutureAppointment(appointment);

        appointment.cancel();

        return saveAppointment(appointment);
    }

    // Complete a consultation

    public AppointmentResponse completeAppointment(

            String id,
            Authentication authentication

    ) {

        Appointment appointment =
                findAccessibleAppointment(id, authentication);

        requireBooked(appointment);

        if (appointment.getStartAt().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Consultation has not started."
            );
        }

        appointment.complete();

        return saveAppointment(appointment);
    }

    // Validate doctor and linked user account

    private Doctor requireBookableDoctor(String id) {

        Doctor doctor = doctorRepository.findById(id)

                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Doctor"
                        )
                );

        User user = userRepository.findById(doctor.getUserId())

                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Doctor account is unavailable."
                        )
                );

        if (!doctor.isAvailable()
                || !user.isEnabled()
                || user.getRole() != Role.DOCTOR) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Doctor is not available for appointments."
            );
        }

        return doctor;
    }

    // Validate date and time

    private Instant validateSlot(LocalDateTime dateTime) {

        LocalTime time = dateTime.toLocalTime();

        if (
                time.isBefore(OPEN_TIME)
                        || !time.isBefore(CLOSE_TIME)
                        || time.getMinute() % SLOT_MINUTES != 0
                        || time.getSecond() != 0
                        || time.getNano() != 0
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid consultation time slot."
            );
        }

        Instant startAt = dateTime
                .atZone(HOSPITAL_ZONE)
                .toInstant();

        if (!startAt.isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Appointment must be in the future."
            );
        }

        return startAt;
    }

    // Database-level double-booking protection

    private void ensureIndexes() {

        mongoTemplate.indexOps(Appointment.class)
                .createIndex(

                        new Index()

                                .on(
                                        "doctorId",
                                        Sort.Direction.ASC
                                )

                                .on(
                                        "startAt",
                                        Sort.Direction.ASC
                                )

                                .unique()

                                .named("unique_doctor_booked_slot")

                                .partial(
                                        PartialIndexFilter.of(
                                                Criteria.where("status")
                                                        .is("BOOKED")
                                        )
                                )
                );

        mongoTemplate.indexOps(Appointment.class)
                .createIndex(

                        new Index()

                                .on(
                                        "patientId",
                                        Sort.Direction.ASC
                                )

                                .on(
                                        "startAt",
                                        Sort.Direction.ASC
                                )

                                .unique()

                                .named("unique_patient_booked_slot")

                                .partial(
                                        PartialIndexFilter.of(
                                                Criteria.where("status")
                                                        .is("BOOKED")
                                        )
                                )
                );
    }

    private AppointmentResponse saveAppointment(
            Appointment appointment
    ) {

        ensureIndexes();

        try {

            return AppointmentResponse.from(
                    appointmentRepository.save(appointment)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Doctor or patient already has a booking at this time."
            );

        } catch (OptimisticLockingFailureException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment changed. Please refresh and retry."
            );
        }
    }

    private Appointment findAppointment(String id) {

        return appointmentRepository.findById(id)

                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Appointment"
                        )
                );
    }

    private Appointment findAccessibleAppointment(

            String id,
            Authentication authentication

    ) {

        String ownDoctorId = getDoctorScope(authentication);

        Appointment appointment = findAppointment(id);

        if (ownDoctorId != null
                && !ownDoctorId.equals(
                appointment.getDoctorId()
        )) {

            throw new ResourceNotFoundException(
                    "Appointment"
            );
        }

        return appointment;
    }

    private String getDoctorScope(
            Authentication authentication
    ) {

        if (
                hasRole(authentication, "ADMIN")
                        || hasRole(authentication, "RECEPTIONIST")
        ) {

            return null;
        }

        if (!hasRole(authentication, "DOCTOR")) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        User user = userRepository
                .findByUsername(authentication.getName())

                .filter(User::isEnabled)
                .filter(u -> u.getRole() == Role.DOCTOR)

                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Access denied."
                        )
                );

        Doctor doctor = doctorRepository
                .findByUserId(user.getId())

                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Doctor profile required."
                        )
                );

        return doctor.getId();
    }

    private boolean hasRole(

            Authentication authentication,
            String role

    ) {

        return authentication.getAuthorities()
                .stream()
                .anyMatch(
                        authority -> authority.getAuthority()
                                .equals("ROLE_" + role)
                );
    }

    private void requireBooked(Appointment appointment) {

        if (appointment.getStatus()
                != Appointment.Status.BOOKED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only booked appointments can be modified."
            );
        }
    }

    private void requireFutureAppointment(
            Appointment appointment
    ) {

        if (!appointment.getStartAt().isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointment has already started."
            );
        }
    }

    private String normalizeFilter(String value) {

        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private Pageable createPageable(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        return PageRequest.of(

                page,
                size,

                Sort.by("startAt").descending()
                        .and(Sort.by("id"))
        );
    }

    // Request DTOs

    public record AppointmentRequest(

            @NotBlank
            @Size(max = 80)
            String patientId,

            @NotBlank
            @Size(max = 80)
            String doctorId,

            @NotNull
            LocalDateTime appointmentAt,

            @Size(max = 250)
            String reason

    ) {}

    public record RescheduleRequest(

            @NotNull
            LocalDateTime appointmentAt

    ) {}

    // Response DTOs

    public record AppointmentResponse(

            String id,
            String patientId,
            String doctorId,
            String appointmentAt,
            String endsAt,
            String timeZone,
            int consultationFeeLkr,
            String reason,
            Appointment.Status status,
            Instant createdAt,
            Instant updatedAt

    ) {

        public static AppointmentResponse from(
                Appointment appointment
        ) {

            LocalDateTime start = LocalDateTime.ofInstant(
                    appointment.getStartAt(),
                    HOSPITAL_ZONE
            );

            return new AppointmentResponse(

                    appointment.getId(),
                    appointment.getPatientId(),
                    appointment.getDoctorId(),
                    start.toString(),
                    start.plusMinutes(SLOT_MINUTES).toString(),
                    HOSPITAL_ZONE.getId(),
                    appointment.getConsultationFeeLkr(),
                    appointment.getReason(),
                    appointment.getStatus(),
                    appointment.getCreatedAt(),
                    appointment.getUpdatedAt()
            );
        }
    }

    public record AvailableSlotsResponse(

            String doctorId,
            String date,
            String timeZone,
            int slotMinutes,
            List<String> availableSlots

    ) {}

    public record AppointmentPage(

            List<AppointmentResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {

        public static AppointmentPage from(
                Page<Appointment> result
        ) {

            return new AppointmentPage(

                    result.getContent()
                            .stream()
                            .map(AppointmentResponse::from)
                            .toList(),

                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }
    }
}