package com.hms.hospital_management_system.pharmacy;

import com.hms.hospital_management_system.exception.ResourceNotFoundException;

import com.hms.hospital_management_system.medicalrecord.MedicalRecord;
import com.hms.hospital_management_system.medicalrecord.MedicalRecord.Prescription;
import com.hms.hospital_management_system.medicalrecord.MedicalRecordRepository;

import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;

import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.IndexOptions;

import jakarta.annotation.PostConstruct;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class PharmacyService {

    private final MedicineRepository medicineRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public PharmacyService(
            MedicineRepository medicineRepository,
            MedicalRecordRepository medicalRecordRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate
    ) {

        this.medicineRepository = medicineRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
    }

    // ==========================================
    // DATABASE INDEXES
    // ==========================================

    @PostConstruct
    public void initializeIndexes() {

        mongoTemplate
                .getCollection("medicines")
                .createIndex(
                        Indexes.ascending("code"),
                        new IndexOptions().unique(true)
                );

        mongoTemplate
                .getCollection("medicines")
                .createIndex(
                        Indexes.ascending("nameKey"),
                        new IndexOptions().unique(true)
                );
    }

    // ==========================================
    // CREATE MEDICINE
    // ==========================================

    public MedicineResponse createMedicine(
            MedicineRequest request,
            String username
    ) {

        requireRole(username, Role.ADMIN);

        String code = request.code()
                .trim()
                .toUpperCase(Locale.ROOT);

        String name = request.name().trim();

        String nameKey = normalize(name);

        if (medicineRepository.existsByCode(code)) {

            throw conflict(
                    "Medicine code already exists."
            );
        }

        if (medicineRepository.existsByNameKey(nameKey)) {

            throw conflict(
                    "Medicine name already exists."
            );
        }

        Medicine medicine = new Medicine(
                code,
                name,
                nameKey,
                request.unitPriceLkr()
        );

        try {

            return toResponse(
                    medicineRepository.save(medicine)
            );

        } catch (DuplicateKeyException ex) {

            throw conflict(
                    "Medicine code or name already exists."
            );
        }
    }

    // ==========================================
    // GET MEDICINE CATALOG
    // ==========================================

    public List<MedicineResponse> getMedicines(
            String username
    ) {

        requireRole(
                username,
                Role.ADMIN,
                Role.DOCTOR,
                Role.PHARMACIST
        );

        return medicineRepository
                .findAll(
                        Sort.by("name").ascending()
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==========================================
    // GET SINGLE MEDICINE
    // ==========================================

    public MedicineResponse getMedicine(
            String id,
            String username
    ) {

        requireRole(
                username,
                Role.ADMIN,
                Role.DOCTOR,
                Role.PHARMACIST
        );

        return toResponse(findMedicine(id));
    }

    // ==========================================
    // RESTOCK MEDICINE
    // ==========================================

    public MedicineResponse restockMedicine(
            String id,
            StockRequest request,
            String username
    ) {

        requireRole(
                username,
                Role.ADMIN,
                Role.PHARMACIST
        );

        Medicine medicine = findMedicine(id);

        long newStock =
                (long) medicine.getStockQuantity()
                        + request.quantity();

        if (newStock > 1000000) {

            throw conflict(
                    "Maximum inventory quantity exceeded."
            );
        }

        medicine.restock(
                request.quantity(),
                username
        );

        return toResponse(saveMedicine(medicine));
    }

    // ==========================================
    // GET PRESCRIPTION INFORMATION
    // ==========================================

    public PrescriptionResponse getPrescription(
            String medicalRecordId,
            String username
    ) {

        requireRole(username, Role.PHARMACIST);

        MedicalRecord record =
                findMedicalRecord(medicalRecordId);

        List<Prescription> prescriptions =
                record.getPrescriptions();

        List<PrescriptionItem> items =
                new ArrayList<>();

        if (prescriptions != null) {

            for (
                    int i = 0;
                    i < prescriptions.size();
                    i++
            ) {

                Prescription prescription =
                        prescriptions.get(i);

                items.add(
                        new PrescriptionItem(
                                i,
                                prescription.medicineName(),
                                prescription.dosage(),
                                prescription.frequency(),
                                prescription.duration(),
                                prescription.instructions()
                        )
                );
            }
        }

        return new PrescriptionResponse(
                record.getId(),
                record.getPatientId(),
                items
        );
    }

    // ==========================================
    // DISPENSE PRESCRIBED MEDICINE
    // ==========================================

    public MedicineResponse dispenseMedicine(
            String id,
            DispenseRequest request,
            String username
    ) {

        requireRole(username, Role.PHARMACIST);

        Medicine medicine = findMedicine(id);

        MedicalRecord record =
                findMedicalRecord(
                        request.medicalRecordId()
                );

        List<Prescription> prescriptions =
                record.getPrescriptions();

        int index = request.prescriptionIndex();

        if (prescriptions == null
                || index < 0
                || index >= prescriptions.size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid prescription index."
            );
        }

        Prescription prescription =
                prescriptions.get(index);

        if (!normalize(prescription.medicineName())
                .equals(medicine.getNameKey())) {

            throw conflict(
                    "Selected medicine does not match " +
                            "the doctor's prescription."
            );
        }

        if (medicine.hasDispensed(
                record.getId(),
                index
        )) {

            throw conflict(
                    "This prescription item has already " +
                            "been dispensed."
            );
        }

        if (medicine.getStockQuantity()
                < request.quantity()) {

            throw conflict(
                    "Insufficient medicine stock."
            );
        }

        medicine.dispense(
                request.quantity(),
                record.getId(),
                index,
                record.getPatientId(),
                username
        );

        return toResponse(saveMedicine(medicine));
    }

    // ==========================================
    // STOCK MOVEMENT HISTORY
    // ==========================================

    public List<Medicine.StockMovement> getHistory(
            String id,
            String username
    ) {

        requireRole(username, Role.PHARMACIST);

        return findMedicine(id).getMovements();
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private Medicine findMedicine(String id) {

        return medicineRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Medicine"
                        )
                );
    }

    private MedicalRecord findMedicalRecord(
            String medicalRecordId
    ) {

        return medicalRecordRepository
                .findById(medicalRecordId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Medical record"
                        )
                );
    }

    private Medicine saveMedicine(Medicine medicine) {

        try {

            return medicineRepository.save(medicine);

        } catch (
                OptimisticLockingFailureException ex
        ) {

            throw conflict(
                    "Inventory was modified by another user. " +
                            "Reload the stock and try again."
            );
        }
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
                                "User account unavailable."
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

    private String normalize(String value) {

        return value
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException conflict(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }

    private MedicineResponse toResponse(
            Medicine medicine
    ) {

        return new MedicineResponse(
                medicine.getId(),
                medicine.getCode(),
                medicine.getName(),
                medicine.getUnitPriceLkr(),
                medicine.getStockQuantity(),
                medicine.getCreatedAt(),
                medicine.getUpdatedAt()
        );
    }

    // ==========================================
    // REQUEST DTOs
    // ==========================================

    public record MedicineRequest(

            @NotBlank
            @Size(max = 30)
            @Pattern(regexp = "[A-Za-z0-9_-]+")
            String code,

            @NotBlank
            @Size(max = 150)
            String name,

            @NotNull
            @PositiveOrZero
            @Max(10000000)
            Integer unitPriceLkr

    ) {
    }

    public record StockRequest(

            @NotNull
            @Positive
            @Max(1000000)
            Integer quantity

    ) {
    }

    public record DispenseRequest(

            @NotBlank
            String medicalRecordId,

            @NotNull
            @PositiveOrZero
            Integer prescriptionIndex,

            @NotNull
            @Positive
            @Max(1000000)
            Integer quantity

    ) {
    }

    // ==========================================
    // RESPONSE DTOs
    // ==========================================

    public record MedicineResponse(

            String id,
            String code,
            String name,
            int unitPriceLkr,
            int stockQuantity,
            Instant createdAt,
            Instant updatedAt

    ) {
    }

    public record PrescriptionItem(

            int index,
            String medicineName,
            String dosage,
            String frequency,
            String duration,
            String instructions

    ) {
    }

    public record PrescriptionResponse(

            String medicalRecordId,
            String patientId,
            List<PrescriptionItem> prescriptions

    ) {
    }
}