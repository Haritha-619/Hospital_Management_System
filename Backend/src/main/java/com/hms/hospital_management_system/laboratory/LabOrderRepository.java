package com.hms.hospital_management_system.laboratory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface LabOrderRepository
        extends MongoRepository<LabOrder, String> {

    Page<LabOrder> findByDoctorId(
            String doctorId,
            Pageable pageable
    );

    Optional<LabOrder> findByIdAndDoctorId(
            String id,
            String doctorId
    );
}