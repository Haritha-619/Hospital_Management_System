package com.hms.hospital_management_system.doctor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface DoctorRepository
        extends MongoRepository<Doctor, String> {

    Optional<Doctor> findByUserId(String userId);

    Page<Doctor> findByDepartmentId(
            String departmentId,
            Pageable pageable
    );

    Page<Doctor>
    findByFullNameContainingIgnoreCaseOrSpecializationContainingIgnoreCase(
            String fullName,
            String specialization,
            Pageable pageable
    );
}