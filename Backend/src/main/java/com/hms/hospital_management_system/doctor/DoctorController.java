package com.hms.hospital_management_system.doctor;

import com.hms.hospital_management_system.doctor.DoctorService.DoctorPage;
import com.hms.hospital_management_system.doctor.DoctorService.DoctorRequest;
import com.hms.hospital_management_system.doctor.DoctorService.DoctorResponse;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/doctors")
public class DoctorController {

    private final DoctorService service;

    public DoctorController(DoctorService service) {

        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DoctorResponse> createDoctor(
            @Valid @RequestBody DoctorRequest request
    ) {

        DoctorResponse doctor = service.createDoctor(request);

        return ResponseEntity.created(
                URI.create("/api/v1/doctors/" + doctor.id())
        ).body(doctor);
    }

    @GetMapping
    public DoctorPage getAllDoctors(

            @RequestParam(
                    name = "departmentId",
                    required = false
            )
            String departmentId,

            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            )
            int page,

            @RequestParam(
                    name = "size",
                    defaultValue = "20"
            )
            int size

    ) {

        return service.getAllDoctors(
                departmentId,
                page,
                size
        );
    }

    @GetMapping("/{id}")
    public DoctorResponse getDoctorById(
            @PathVariable("id") String id
    ) {

        return service.getDoctorById(id);
    }

    @PutMapping("/{id}")
    public DoctorResponse updateDoctor(

            @PathVariable("id") String id,

            @Valid @RequestBody DoctorRequest request

    ) {

        return service.updateDoctor(id, request);
    }

    @GetMapping("/search")
    public DoctorPage searchDoctors(

            @RequestParam("q") String query,

            @RequestParam(
                    name = "page",
                    defaultValue = "0"
            )
            int page,

            @RequestParam(
                    name = "size",
                    defaultValue = "20"
            )
            int size

    ) {

        return service.searchDoctors(query, page, size);
    }
}