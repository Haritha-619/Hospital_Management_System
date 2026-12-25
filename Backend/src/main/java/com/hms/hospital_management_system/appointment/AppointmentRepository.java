package com.hms.hospital_management_system.appointment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AppointmentRepository
        extends MongoRepository<Appointment, String> {

    Page<Appointment> findByDoctorId(
            String doctorId,
            Pageable pageable
    );

    Page<Appointment> findByPatientId(
            String patientId,
            Pageable pageable
    );

    Page<Appointment> findByDoctorIdAndPatientId(
            String doctorId,
            String patientId,
            Pageable pageable
    );

    @Query("""
        {
            'doctorId': ?0,
            'status': ?1,
            'startAt': {
                '$gte': ?2,
                '$lt': ?3
            }
        }
        """)
    List<Appointment>
    findByDoctorIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(

            String doctorId,
            Appointment.Status status,
            Instant start,
            Instant end
    );
}