package com.hms.hospital_management_system.laboratory;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class LaboratoryController {

    private final LaboratoryService laboratoryService;

    public LaboratoryController(
            LaboratoryService laboratoryService
    ) {

        this.laboratoryService = laboratoryService;
    }

    // ==========================================
    // LABORATORY TEST CATALOG
    // ==========================================

    @PostMapping("/lab-tests")
    @ResponseStatus(HttpStatus.CREATED)
    public LabTest createTest(

            @Valid @RequestBody
            LaboratoryService.LabTestRequest request,

            Principal principal

    ) {

        return laboratoryService.createTest(
                request,
                principal.getName()
        );
    }

    @GetMapping("/lab-tests")
    public List<LabTest> getTests(
            Principal principal
    ) {

        return laboratoryService.getTests(
                principal.getName()
        );
    }

    // ==========================================
    // LABORATORY ORDERS
    // ==========================================

    @PostMapping("/lab-orders")
    @ResponseStatus(HttpStatus.CREATED)
    public LabOrder requestTest(

            @Valid @RequestBody
            LaboratoryService.LabOrderRequest request,

            Principal principal

    ) {

        return laboratoryService.requestTest(
                request,
                principal.getName()
        );
    }

    @GetMapping("/lab-orders")
    public LaboratoryService.LabOrderPage getOrders(

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size,

            Principal principal

    ) {

        return laboratoryService.getOrders(
                principal.getName(),
                page,
                size
        );
    }

    @GetMapping("/lab-orders/{id}")
    public LabOrder getOrder(

            @PathVariable String id,

            Principal principal

    ) {

        return laboratoryService.getOrder(
                id,
                principal.getName()
        );
    }

    // ==========================================
    // SAMPLE COLLECTION
    // ==========================================

    @PatchMapping("/lab-orders/{id}/collect")
    public LabOrder collectSample(

            @PathVariable String id,

            Principal principal

    ) {

        return laboratoryService.collectSample(
                id,
                principal.getName()
        );
    }

    // ==========================================
    // RESULT COMPLETION
    // ==========================================

    @PatchMapping("/lab-orders/{id}/complete")
    public LabOrder completeOrder(

            @PathVariable String id,

            @Valid @RequestBody
            LaboratoryService.ResultRequest request,

            Principal principal

    ) {

        return laboratoryService.completeOrder(
                id,
                request,
                principal.getName()
        );
    }

    // ==========================================
    // CANCEL LABORATORY ORDER
    // ==========================================

    @PatchMapping("/lab-orders/{id}/cancel")
    public LabOrder cancelOrder(

            @PathVariable String id,

            Principal principal

    ) {

        return laboratoryService.cancelOrder(
                id,
                principal.getName()
        );
    }
}