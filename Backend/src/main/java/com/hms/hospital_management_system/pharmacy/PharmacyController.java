package com.hms.hospital_management_system.pharmacy;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PharmacyController {

    private final PharmacyService pharmacyService;

    public PharmacyController(
            PharmacyService pharmacyService
    ) {

        this.pharmacyService = pharmacyService;
    }

    // ==========================================
    // CREATE MEDICINE
    // ==========================================

    @PostMapping("/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    public PharmacyService.MedicineResponse createMedicine(

            @Valid @RequestBody
            PharmacyService.MedicineRequest request,

            Principal principal

    ) {

        return pharmacyService.createMedicine(
                request,
                principal.getName()
        );
    }

    // ==========================================
    // RETRIEVE MEDICINES
    // ==========================================

    @GetMapping("/medicines")
    public List<PharmacyService.MedicineResponse> getMedicines(

            Principal principal

    ) {

        return pharmacyService.getMedicines(
                principal.getName()
        );
    }

    @GetMapping("/medicines/{id}")
    public PharmacyService.MedicineResponse getMedicine(

            @PathVariable String id,

            Principal principal

    ) {

        return pharmacyService.getMedicine(
                id,
                principal.getName()
        );
    }

    // ==========================================
    // RESTOCK MEDICINE
    // ==========================================

    @PatchMapping("/medicines/{id}/restock")
    public PharmacyService.MedicineResponse restockMedicine(

            @PathVariable String id,

            @Valid @RequestBody
            PharmacyService.StockRequest request,

            Principal principal

    ) {

        return pharmacyService.restockMedicine(
                id,
                request,
                principal.getName()
        );
    }

    // ==========================================
    // GET PRESCRIPTION
    // ==========================================

    @GetMapping("/pharmacy/prescriptions/{id}")
    public PharmacyService.PrescriptionResponse getPrescription(

            @PathVariable String id,

            Principal principal

    ) {

        return pharmacyService.getPrescription(
                id,
                principal.getName()
        );
    }

    // ==========================================
    // DISPENSE MEDICINE
    // ==========================================

    @PostMapping("/medicines/{id}/dispense")
    public PharmacyService.MedicineResponse dispenseMedicine(

            @PathVariable String id,

            @Valid @RequestBody
            PharmacyService.DispenseRequest request,

            Principal principal

    ) {

        return pharmacyService.dispenseMedicine(
                id,
                request,
                principal.getName()
        );
    }

    // ==========================================
    // INVENTORY TRANSACTION HISTORY
    // ==========================================

    @GetMapping("/medicines/{id}/history")
    public List<Medicine.StockMovement> getHistory(

            @PathVariable String id,

            Principal principal

    ) {

        return pharmacyService.getHistory(
                id,
                principal.getName()
        );
    }
}