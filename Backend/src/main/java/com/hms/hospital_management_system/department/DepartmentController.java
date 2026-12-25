package com.hms.hospital_management_system.department;

import com.hms.hospital_management_system.department.DepartmentService.DepartmentRequest;
import com.hms.hospital_management_system.department.DepartmentService.DepartmentResponse;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentService service;

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DepartmentResponse> createDepartment(
            @Valid @RequestBody DepartmentRequest request
    ) {

        DepartmentResponse department =
                service.createDepartment(request);

        return ResponseEntity.created(
                URI.create(
                        "/api/v1/departments/" + department.id()
                )
        ).body(department);
    }

    @GetMapping
    public List<DepartmentResponse> getAllDepartments() {

        return service.getAllDepartments();
    }

    @GetMapping("/{id}")
    public DepartmentResponse getDepartmentById(
            @PathVariable("id") String id
    ) {

        return service.getDepartmentById(id);
    }

    @PutMapping("/{id}")
    public DepartmentResponse updateDepartment(
            @PathVariable("id") String id,
            @Valid @RequestBody DepartmentRequest request
    ) {

        return service.updateDepartment(id, request);
    }
}