package com.hms.hospital_management_system.medicalrecord;

import com.hms.hospital_management_system.medicalrecord.MedicalRecordService.*;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/medical-records")
public class MedicalRecordController {

    private final MedicalRecordService service;

    public MedicalRecordController(
            MedicalRecordService service
    ) {

        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MedicalRecordResponse>
    createMedicalRecord(

            @Valid @RequestBody MedicalRecordRequest request,

            Authentication authentication

    ) {

        MedicalRecordResponse record =

                service.createMedicalRecord(
                        request,
                        authentication
                );

        return ResponseEntity.created(

                URI.create(
                        "/api/v1/medical-records/" + record.id()
                )

        ).body(record);
    }

    @GetMapping
    public MedicalRecordPage getAllMedicalRecords(

            @RequestParam(
                    name = "patientId",
                    required = false
            )
            String patientId,

            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            )
            int page,

            @RequestParam(
                    name = "size",
                    defaultValue = "20"
            )
            int size,

            Authentication authentication

    ) {

        return service.getAllMedicalRecords(

                patientId,
                page,
                size,
                authentication
        );
    }

    @GetMapping("/{id}")
    public MedicalRecordResponse getMedicalRecordById(

            @PathVariable("id") String id,

            Authentication authentication

    ) {

        return service.getMedicalRecordById(

                id,
                authentication
        );
    }

    @GetMapping("/appointment/{id}")
    public MedicalRecordResponse getRecordByAppointment(

            @PathVariable("id") String appointmentId,

            Authentication authentication

    ) {

        return service.getRecordByAppointment(

                appointmentId,
                authentication
        );
    }

    @PatchMapping("/{id}/addendum")
    public MedicalRecordResponse addAddendum(

            @PathVariable("id") String id,

            @Valid @RequestBody AddendumRequest request,

            Authentication authentication

    ) {

        return service.addAddendum(

                id,
                request,
                authentication
        );
    }
}