package com.hms.hospital_management_system.laboratory;

import com.hms.hospital_management_system.appointment.Appointment;
import com.hms.hospital_management_system.appointment.AppointmentRepository;

import com.hms.hospital_management_system.doctor.Doctor;
import com.hms.hospital_management_system.doctor.DoctorRepository;

import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;
import com.hms.hospital_management_system.user.Role;

import com.hms.hospital_management_system.exception.ResourceNotFoundException;

import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.IndexOptions;

import jakarta.annotation.PostConstruct;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.data.mongodb.core.MongoTemplate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class LaboratoryService {

    private final LabTestRepository labTestRepository;
    private final LabOrderRepository labOrderRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public LaboratoryService(
            LabTestRepository labTestRepository,
            LabOrderRepository labOrderRepository,
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate
    ) {

        this.labTestRepository = labTestRepository;
        this.labOrderRepository = labOrderRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // ==========================================
    // DATABASE INDEXES
    // ==========================================

    @PostConstruct
    public void initializeIndexes() {

        mongoTemplate
                .getCollection("lab_tests")
                .createIndex(
                        Indexes.ascending("code"),
                        new IndexOptions().unique(true)
                );

        mongoTemplate
                .getCollection("lab_orders")
                .createIndex(
                        Indexes.ascending("doctorId")
                );
    }

    // ==========================================
    // CREATE TEST CATALOG
    // ==========================================

    public LabTest createTest(
            LabTestRequest request,
            String username
    ) {

        requireRole(username, Role.ADMIN);

        String code = request.code()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (labTestRepository.existsByCode(code)) {

            throw conflict(
                    "Laboratory test code already exists."
            );
        }

        LabTest test = new LabTest(
                code,
                request.name().trim(),
                request.priceLkr()
        );

        try {
            return labTestRepository.save(test);

        } catch (DuplicateKeyException ex) {

            throw conflict(
                    "Laboratory test code already exists."
            );
        }
    }

    // ==========================================
    // GET TEST CATALOG
    // ==========================================

    public List<LabTest> getTests(String username) {

        requireRole(
                username,
                Role.ADMIN,
                Role.DOCTOR,
                Role.LAB_STAFF
        );

        return labTestRepository.findAll(
                Sort.by("code").ascending()
        );
    }

    // ==========================================
    // REQUEST LABORATORY TEST
    // ==========================================

    public LabOrder requestTest(
            LabOrderRequest request,
            String username
    ) {

        User user = requireRole(username, Role.DOCTOR);

        Doctor doctor = getDoctor(user);

        Appointment appointment = appointmentRepository
                .findById(request.appointmentId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Appointment"
                        )
                );

        if (!doctor.getId().equals(
                appointment.getDoctorId()
        )) {

            throw new ResourceNotFoundException(
                    "Appointment"
            );
        }

        String appointmentStatus =
                appointment.getStatus().name();

        if (!appointmentStatus.equals("BOOKED")
                && !appointmentStatus.equals("COMPLETED")) {

            throw conflict(
                    "Laboratory tests cannot be requested " +
                            "for this appointment status."
            );
        }

        LabTest test = labTestRepository
                .findById(request.testId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Laboratory test"
                        )
                );

        LabOrder order = new LabOrder(
                appointment.getId(),
                appointment.getPatientId(),
                doctor.getId(),
                test,
                username
        );

        return labOrderRepository.save(order);
    }

    // ==========================================
    // RETRIEVE LABORATORY ORDERS
    // ==========================================

    public LabOrderPage getOrders(
            String username,
            int page,
            int size
    ) {

        User user = requireRole(
                username,
                Role.DOCTOR,
                Role.LAB_STAFF
        );

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by("requestedAt").descending()
        );

        Page<LabOrder> result;

        if (user.getRole() == Role.DOCTOR) {

            Doctor doctor = getDoctor(user);

            result = labOrderRepository.findByDoctorId(
                    doctor.getId(),
                    pageable
            );

        } else {

            result = labOrderRepository.findAll(pageable);
        }

        return new LabOrderPage(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    // ==========================================
    // GET SINGLE LABORATORY ORDER
    // ==========================================

    public LabOrder getOrder(
            String id,
            String username
    ) {

        User user = requireRole(
                username,
                Role.DOCTOR,
                Role.LAB_STAFF
        );

        if (user.getRole() == Role.DOCTOR) {

            Doctor doctor = getDoctor(user);

            return labOrderRepository
                    .findByIdAndDoctorId(id, doctor.getId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Laboratory order"
                            )
                    );
        }

        return findOrder(id);
    }

    // ==========================================
    // SAMPLE COLLECTION
    // ==========================================

    public LabOrder collectSample(
            String id,
            String username
    ) {

        requireRole(username, Role.LAB_STAFF);

        LabOrder order = findOrder(id);

        if (order.getStatus()
                != LabOrder.Status.REQUESTED) {

            throw conflict(
                    "Order is not awaiting sample collection."
            );
        }

        order.collectSample(username);

        return saveOrder(order);
    }

    // ==========================================
    // RECORD LABORATORY RESULT
    // ==========================================

    public LabOrder completeOrder(
            String id,
            ResultRequest request,
            String username
    ) {

        requireRole(username, Role.LAB_STAFF);

        LabOrder order = findOrder(id);

        if (order.getStatus()
                != LabOrder.Status.SAMPLE_COLLECTED) {

            throw conflict(
                    "Sample must be collected before completion."
            );
        }

        order.complete(
                request.result().trim(),
                username
        );

        return saveOrder(order);
    }

    // ==========================================
    // CANCEL LABORATORY ORDER
    // ==========================================

    public LabOrder cancelOrder(
            String id,
            String username
    ) {

        User user = requireRole(
                username,
                Role.DOCTOR
        );

        Doctor doctor = getDoctor(user);

        LabOrder order = labOrderRepository
                .findByIdAndDoctorId(id, doctor.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Laboratory order"
                        )
                );

        if (order.getStatus()
                != LabOrder.Status.REQUESTED) {

            throw conflict(
                    "Only requested orders can be cancelled."
            );
        }

        order.cancel(username);

        return saveOrder(order);
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private LabOrder findOrder(String id) {

        return labOrderRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Laboratory order"
                        )
                );
    }

    private LabOrder saveOrder(LabOrder order) {

        try {
            return labOrderRepository.save(order);

        } catch (OptimisticLockingFailureException ex) {

            throw conflict(
                    "Order was modified by another user. " +
                            "Reload the order and try again."
            );
        }
    }

    private Doctor getDoctor(User user) {

        return doctorRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Doctor profile is not configured."
                        )
                );
    }

    private User requireRole(
            String username,
            Role... allowedRoles
    ) {

        User user = userRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "User account is unavailable."
                        )
                );

        if (!user.isEnabled()
                || !Arrays.asList(allowedRoles)
                .contains(user.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }

        return user;
    }

    private ResponseStatusException conflict(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }

    // ==========================================
    // REQUEST AND RESPONSE DTOs
    // ==========================================

    public record LabTestRequest(

            @NotBlank
            @Size(max = 24)
            @Pattern(regexp = "[A-Za-z0-9_-]+")
            String code,

            @NotBlank
            @Size(max = 150)
            String name,

            @NotNull
            @PositiveOrZero
            @Max(10000000)
            Integer priceLkr

    ) {
    }

    public record LabOrderRequest(

            @NotBlank
            String appointmentId,

            @NotBlank
            String testId

    ) {
    }

    public record ResultRequest(

            @NotBlank
            @Size(max = 10000)
            String result

    ) {
    }

    public record LabOrderPage(

            List<LabOrder> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {
    }
}