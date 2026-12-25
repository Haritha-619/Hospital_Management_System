package com.hms.hospital_management_system.admission;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface WardRepository
        extends MongoRepository<Ward, String> {
}