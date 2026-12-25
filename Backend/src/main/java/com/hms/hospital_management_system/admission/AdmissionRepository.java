package com.hms.hospital_management_system.admission;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AdmissionRepository
        extends MongoRepository<Admission, String> {

    Page<Admission> findByPatientId(
            String patientId,
            Pageable pageable
    );

    Page<Admission> findByDoctorId(
            String doctorId,
            Pageable pageable
    );

    Page<Admission> findByDoctorIdAndPatientId(
            String doctorId,
            String patientId,
            Pageable pageable
    );

    List<Admission> findByStatusAndBedIdIn(
            Admission.Status status,
            List<String> bedIds
    );
}