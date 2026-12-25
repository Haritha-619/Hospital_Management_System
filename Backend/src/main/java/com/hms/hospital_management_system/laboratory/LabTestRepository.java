package com.hms.hospital_management_system.laboratory;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface LabTestRepository
        extends MongoRepository<LabTest, String> {

    boolean existsByCode(String code);
}