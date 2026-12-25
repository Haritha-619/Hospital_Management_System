package com.hms.hospital_management_system.medicalrecord;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface MedicalRecordRepository
        extends MongoRepository<MedicalRecord, String> {

    Optional<MedicalRecord> findByIdAndDoctorId(
            String id,
            String doctorId
    );

    Optional<MedicalRecord>
    findByAppointmentIdAndDoctorId(
            String appointmentId,
            String doctorId
    );

    Page<MedicalRecord> findByDoctorId(
            String doctorId,
            Pageable pageable
    );

    Page<MedicalRecord> findByDoctorIdAndPatientId(
            String doctorId,
            String patientId,
            Pageable pageable
    );
}