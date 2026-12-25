package com.hms.hospital_management_system.medicalrecord;

import com.hms.hospital_management_system.appointment.Appointment;
import com.hms.hospital_management_system.appointment.AppointmentRepository;

import com.hms.hospital_management_system.doctor.Doctor;
import com.hms.hospital_management_system.doctor.DoctorRepository;

import com.hms.hospital_management_system.exception.ResourceNotFoundException;

import com.hms.hospital_management_system.patient.PatientRepository;
import com.hms.hospital_management_system.medicalrecord.MedicalRecord.Prescription;
import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository recordRepository;

    private final AppointmentRepository appointmentRepository;

    private final PatientRepository patientRepository;

    private final DoctorRepository doctorRepository;

    private final UserRepository userRepository;

    private final MongoTemplate mongoTemplate;

    public MedicalRecordService(

            MedicalRecordRepository recordRepository,
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate

    ) {

        this.recordRepository = recordRepository;

        this.appointmentRepository = appointmentRepository;

        this.patientRepository = patientRepository;

        this.doctorRepository = doctorRepository;

        this.userRepository = userRepository;

        this.mongoTemplate = mongoTemplate;
    }

    // Create a clinical record

    public MedicalRecordResponse createMedicalRecord(

            MedicalRecordRequest request,
            Authentication authentication

    ) {

        Doctor doctor = getAuthenticatedDoctor(authentication);

        Appointment appointment = appointmentRepository

                .findById(request.appointmentId().trim())

                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Appointment"
                        )
                );

        // Prevent access to another doctor's appointment

        if (!doctor.getId().equals(
                appointment.getDoctorId()
        )) {

            throw new ResourceNotFoundException(
                    "Appointment"
            );
        }

        // Only completed appointments are accepted

        if (appointment.getStatus()
                != Appointment.Status.COMPLETED

                || appointment.getStartAt()
                .isAfter(Instant.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A completed consultation is required."
            );
        }

        if (!patientRepository.existsById(
                appointment.getPatientId()
        )) {

            throw new ResourceNotFoundException("Patient");
        }

        MedicalRecord record = new MedicalRecord();

        record.createRecord(

                appointment.getId(),
                appointment.getPatientId(),
                doctor.getId(),

                normalize(request.symptoms()),
                request.diagnosis().trim(),
                normalize(request.clinicalNotes()),

                request.prescriptions()
        );

        // Each appointment can have only one medical record

        mongoTemplate.indexOps(MedicalRecord.class)
                .createIndex(

                        new Index()

                                .on(
                                        "appointmentId",
                                        Sort.Direction.ASC
                                )

                                .unique()

                                .named(
                                        "unique_appointment_medical_record"
                                )
                );

        try {

            return MedicalRecordResponse.from(
                    recordRepository.save(record)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Medical record already exists for this appointment."
            );
        }
    }

    // Retrieve one medical record

    public MedicalRecordResponse getMedicalRecordById(

            String id,
            Authentication authentication

    ) {

        Doctor doctor = getAuthenticatedDoctor(
                authentication
        );

        return MedicalRecordResponse.from(

                findOwnedRecord(id, doctor.getId())
        );
    }

    // Retrieve medical record by appointment

    public MedicalRecordResponse getRecordByAppointment(

            String appointmentId,
            Authentication authentication

    ) {

        Doctor doctor =
                getAuthenticatedDoctor(authentication);

        MedicalRecord record = recordRepository

                .findByAppointmentIdAndDoctorId(

                        appointmentId,
                        doctor.getId()
                )

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Medical record"
                        )
                );

        return MedicalRecordResponse.from(record);
    }

    // Retrieve doctor's medical records

    public MedicalRecordPage getAllMedicalRecords(

            String patientId,
            int page,
            int size,
            Authentication authentication

    ) {

        Doctor doctor =
                getAuthenticatedDoctor(authentication);

        Pageable pageable = createPageable(page, size);

        Page<MedicalRecord> result;

        if (patientId == null || patientId.isBlank()) {

            result = recordRepository.findByDoctorId(
                    doctor.getId(),
                    pageable
            );

        } else {

            result = recordRepository
                    .findByDoctorIdAndPatientId(

                            doctor.getId(),
                            patientId.trim(),
                            pageable
                    );
        }

        return MedicalRecordPage.from(result);
    }

    // Append a correction without overwriting original record

    public MedicalRecordResponse addAddendum(

            String id,
            AddendumRequest request,
            Authentication authentication

    ) {

        Doctor doctor =
                getAuthenticatedDoctor(authentication);

        MedicalRecord record = findOwnedRecord(
                id,
                doctor.getId()
        );

        if (record.getAddenda().size() >= 100) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Medical record has reached its addendum limit."
            );
        }

        record.addAddendum(

                doctor.getId(),
                request.notes().trim()
        );

        try {

            return MedicalRecordResponse.from(
                    recordRepository.save(record)
            );

        } catch (OptimisticLockingFailureException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Record changed. Please refresh and retry."
            );
        }
    }

    // Verify the authenticated doctor

    private Doctor getAuthenticatedDoctor(

            Authentication authentication

    ) {

        boolean doctorRole = authentication

                .getAuthorities()

                .stream()

                .anyMatch(
                        authority -> authority
                                .getAuthority()
                                .equals("ROLE_DOCTOR")
                );

        if (!doctorRole) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Doctor access required."
            );
        }

        User user = userRepository

                .findByUsername(
                        authentication.getName()
                )

                .filter(User::isEnabled)

                .filter(u -> u.getRole() == Role.DOCTOR)

                .orElseThrow(

                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Doctor account unavailable."
                        )
                );

        return doctorRepository.findByUserId(
                        user.getId()
                )

                .orElseThrow(

                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Doctor profile required."
                        )
                );
    }

    // Find a record owned by this doctor only

    private MedicalRecord findOwnedRecord(

            String id,
            String doctorId

    ) {

        return recordRepository

                .findByIdAndDoctorId(id, doctorId)

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Medical record"
                        )
                );
    }

    private String normalize(String value) {

        return value == null
                ? null
                : value.trim();
    }

    private Pageable createPageable(

            int page,
            int size

    ) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        return PageRequest.of(

                page,
                size,

                Sort.by("createdAt").descending()
                        .and(Sort.by("id"))
        );
    }

    // Request DTO

    public record MedicalRecordRequest(

            @NotBlank
            @Size(max = 80)
            String appointmentId,

            @Size(max = 2000)
            String symptoms,

            @NotBlank
            @Size(max = 2000)
            String diagnosis,

            @Size(max = 4000)
            String clinicalNotes,


            @NotNull
            @Size(max = 20)
            List<@NotNull @Valid Prescription>
                    prescriptions
    ) {}

    public record AddendumRequest(

            @NotBlank
            @Size(max = 4000)
            String notes

    ) {}

    // Response DTO

    public record MedicalRecordResponse(

            String id,
            String appointmentId,
            String patientId,
            String doctorId,
            String symptoms,
            String diagnosis,
            String clinicalNotes,

            List<MedicalRecord.Prescription> prescriptions,

            List<MedicalRecord.Addendum> addenda,

            Instant createdAt,
            Instant updatedAt

    ) {

        public static MedicalRecordResponse from(
                MedicalRecord record
        ) {

            return new MedicalRecordResponse(

                    record.getId(),
                    record.getAppointmentId(),
                    record.getPatientId(),
                    record.getDoctorId(),

                    record.getSymptoms(),
                    record.getDiagnosis(),
                    record.getClinicalNotes(),

                    record.getPrescriptions(),
                    record.getAddenda(),

                    record.getCreatedAt(),
                    record.getUpdatedAt()
            );
        }
    }

    // Pagination response DTO

    public record MedicalRecordPage(

            List<MedicalRecordResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {

        public static MedicalRecordPage from(
                Page<MedicalRecord> result
        ) {

            return new MedicalRecordPage(

                    result.getContent()

                            .stream()

                            .map(MedicalRecordResponse::from)

                            .toList(),

                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }
    }
}