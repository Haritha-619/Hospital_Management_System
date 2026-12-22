package com.hms.hospital_management_system.patient.dto;

import com.hms.hospital_management_system.patient.Patient;

import java.time.Instant;
import java.time.LocalDate;

public record PatientResponse(

        String id,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        Patient.Gender gender,
        String phoneNumber,
        String address,
        Instant createdAt,
        Instant updatedAt

) {

    public static PatientResponse from(Patient patient) {

        return new PatientResponse(
                patient.getId(),
                patient.getFirstName(),
                patient.getLastName(),
                patient.getDateOfBirth(),
                patient.getGender(),
                patient.getPhoneNumber(),
                patient.getAddress(),
                patient.getCreatedAt(),
                patient.getUpdatedAt()
        );
    }
}