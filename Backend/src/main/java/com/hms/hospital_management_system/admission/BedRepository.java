package com.hms.hospital_management_system.admission;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BedRepository
        extends MongoRepository<Bed, String> {

    List<Bed> findByWardIdOrderByBedNumberAsc(
            String wardId
    );
}