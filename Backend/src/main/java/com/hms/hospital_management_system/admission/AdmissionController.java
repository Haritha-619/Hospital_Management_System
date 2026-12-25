package com.hms.hospital_management_system.admission;

import com.hms.hospital_management_system.admission.AdmissionService.*;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AdmissionController {

    private final AdmissionService service;

    public AdmissionController(AdmissionService service) {

        this.service = service;
    }

    @PostMapping("/wards")
    @ResponseStatus(HttpStatus.CREATED)
    public WardResponse createWard(

            @Valid @RequestBody WardRequest request,
            Authentication authentication

    ) {

        return service.createWard(request, authentication);
    }

    @GetMapping("/wards")
    public List<WardResponse> getAllWards() {

        return service.getAllWards();
    }

    @PostMapping("/beds")
    @ResponseStatus(HttpStatus.CREATED)
    public BedResponse createBed(

            @Valid @RequestBody BedRequest request,
            Authentication authentication

    ) {

        return service.createBed(request, authentication);
    }

    @GetMapping("/beds")
    public List<BedResponse> getBeds(

            @RequestParam("wardId") String wardId

    ) {

        return service.getBeds(wardId);
    }

    @PostMapping("/admissions")
    @ResponseStatus(HttpStatus.CREATED)
    public AdmissionResponse admitPatient(

            @Valid @RequestBody AdmissionRequest request,
            Authentication authentication

    ) {

        return service.admitPatient(request, authentication);
    }

    @GetMapping("/admissions")
    public AdmissionPage getAllAdmissions(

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

        return service.getAllAdmissions(

                patientId,
                page,
                size,
                authentication
        );
    }

    @GetMapping("/admissions/{id}")
    public AdmissionResponse getAdmission(

            @PathVariable("id") String id,
            Authentication authentication

    ) {

        return service.getAdmission(id, authentication);
    }

    @PatchMapping("/admissions/{id}/transfer")
    public AdmissionResponse transferPatient(

            @PathVariable("id") String id,

            @Valid @RequestBody TransferRequest request,

            Authentication authentication

    ) {

        return service.transferPatient(

                id,
                request,
                authentication
        );
    }

    @PatchMapping("/admissions/{id}/discharge")
    public AdmissionResponse dischargePatient(

            @PathVariable("id") String id,
            Authentication authentication

    ) {

        return service.dischargePatient(

                id,
                authentication
        );
    }
}