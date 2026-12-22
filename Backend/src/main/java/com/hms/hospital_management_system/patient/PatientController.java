package com.hms.hospital_management_system.patient;

import com.hms.hospital_management_system.patient.dto.PatientRequest;
import com.hms.hospital_management_system.patient.dto.PatientResponse;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(
            PatientService patientService
    ) {
        this.patientService = patientService;
    }

    // Register patient
    @PostMapping
    public ResponseEntity<PatientResponse> createPatient(
            @Valid @RequestBody PatientRequest request
    ) {

        PatientResponse patient =
                patientService.createPatient(request);

        return ResponseEntity
                .created(URI.create(
                        "/api/v1/patients/" + patient.id()
                ))
                .body(patient);
    }

    // List patients
    @GetMapping
    public PatientPage getAllPatients(

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            int size
    ) {

        return PatientPage.from(
                patientService.getAllPatients(page, size)
        );
    }

    // Retrieve patient
    @GetMapping("/{id}")
    public PatientResponse getPatientById(
            @PathVariable("id") String id
    ) {

        return patientService.getPatientById(id);
    }

    // Update patient
    @PutMapping("/{id}")
    public PatientResponse updatePatient(

            @PathVariable("id") String id,

            @Valid @RequestBody PatientRequest request
    ) {

        return patientService.updatePatient(id, request);
    }

    // Search patients
    @GetMapping("/search")
    public PatientPage searchPatients(

            @RequestParam("q") String query,

            @RequestParam(name = "page", defaultValue = "0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            int size
    ) {

        return PatientPage.from(
                patientService.searchPatients(query, page, size)
        );
    }

    public record PatientPage(

            List<PatientResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {

        public static PatientPage from(
                Page<PatientResponse> result
        ) {

            return new PatientPage(
                    result.getContent(),
                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }
    }
}