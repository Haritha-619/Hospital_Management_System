package com.hms.hospital_management_system.department;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface DepartmentRepository
        extends MongoRepository<Department, String> {
}