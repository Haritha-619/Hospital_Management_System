package com.hms.hospital_management_system.patient.dto;

import com.hms.hospital_management_system.patient.Patient;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientRequest(

        @NotBlank
        @Size(max = 80)
        String firstName,

        @NotBlank
        @Size(max = 80)
        String lastName,

        @NotNull
        @PastOrPresent
        LocalDate dateOfBirth,

        @NotNull
        Patient.Gender gender,

        @NotBlank
        @Pattern(regexp = "\\+?[0-9]{7,15}")
        String phoneNumber,

        @Size(max = 300)
        String address

) {
}