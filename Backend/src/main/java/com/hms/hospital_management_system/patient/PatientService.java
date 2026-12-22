package com.hms.hospital_management_system.patient;

import com.hms.hospital_management_system.exception.ResourceNotFoundException;
import com.hms.hospital_management_system.patient.dto.PatientRequest;
import com.hms.hospital_management_system.patient.dto.PatientResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(
            PatientRepository patientRepository
    ) {
        this.patientRepository = patientRepository;
    }

    // Register patient
    public PatientResponse createPatient(
            PatientRequest request
    ) {

        Patient patient = new Patient();

        applyDetails(patient, request);

        return PatientResponse.from(
                patientRepository.save(patient)
        );
    }

    // Retrieve patient by ID
    public PatientResponse getPatientById(String id) {

        return PatientResponse.from(findPatient(id));
    }

    // List patients with pagination
    public Page<PatientResponse> getAllPatients(
            int page,
            int size
    ) {

        return patientRepository
                .findAll(createPageable(page, size))
                .map(PatientResponse::from);
    }

    // Update patient
    public PatientResponse updatePatient(
            String id,
            PatientRequest request
    ) {

        Patient patient = findPatient(id);

        applyDetails(patient, request);

        return PatientResponse.from(
                patientRepository.save(patient)
        );
    }

    // Search patients
    public Page<PatientResponse> searchPatients(
            String query,
            int page,
            int size
    ) {

        String keyword = query.trim();

        if (keyword.isEmpty() || keyword.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid search keyword."
            );
        }

        return patientRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrPhoneNumberContaining(
                        keyword,
                        keyword,
                        keyword,
                        createPageable(page, size)
                )
                .map(PatientResponse::from);
    }

    private Patient findPatient(String id) {

        return patientRepository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Patient"
                        )
                );
    }

    private void applyDetails(
            Patient patient,
            PatientRequest request
    ) {

        patient.updateDetails(
                request.firstName().trim(),
                request.lastName().trim(),
                request.dateOfBirth(),
                request.gender(),
                request.phoneNumber().trim(),
                request.address() == null
                        ? null
                        : request.address().trim()
        );
    }

    private Pageable createPageable(
            int page,
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by("createdAt")
                        .descending()
                        .and(Sort.by("id"))
        );
    }
}