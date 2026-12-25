package com.hms.hospital_management_system.pharmacy;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface MedicineRepository
        extends MongoRepository<Medicine, String> {

    boolean existsByCode(String code);

    boolean existsByNameKey(String nameKey);
}