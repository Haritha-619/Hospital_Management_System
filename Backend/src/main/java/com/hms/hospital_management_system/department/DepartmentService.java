package com.hms.hospital_management_system.department;

import com.hms.hospital_management_system.exception.ResourceNotFoundException;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class DepartmentService {

    private final DepartmentRepository repository;
    private final MongoTemplate mongoTemplate;

    public DepartmentService(
            DepartmentRepository repository,
            MongoTemplate mongoTemplate
    ) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
    }

    public DepartmentResponse createDepartment(
            DepartmentRequest request
    ) {
        Department department = new Department();

        return saveDepartment(department, request);
    }

    public List<DepartmentResponse> getAllDepartments() {

        return repository.findAll(
                        Sort.by("name").ascending()
                ).stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    public DepartmentResponse getDepartmentById(String id) {

        return DepartmentResponse.from(findDepartment(id));
    }

    public DepartmentResponse updateDepartment(
            String id,
            DepartmentRequest request
    ) {
        return saveDepartment(findDepartment(id), request);
    }

    private Department findDepartment(String id) {

        return repository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Department"
                        )
                );
    }

    private DepartmentResponse saveDepartment(
            Department department,
            DepartmentRequest request
    ) {

        department.updateDetails(
                request.code().trim().toUpperCase(Locale.ROOT),
                request.name().trim()
        );

        mongoTemplate.indexOps(Department.class).createIndex(
                new Index()
                        .on("code", Sort.Direction.ASC)
                        .unique()
        );

        try {
            return DepartmentResponse.from(
                    repository.save(department)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Department code already exists."
            );
        }
    }

    public record DepartmentRequest(

            @NotBlank
            @Pattern(regexp = "[A-Za-z0-9_-]{2,20}")
            String code,

            @NotBlank
            @Size(max = 100)
            String name

    ) {}

    public record DepartmentResponse(

            String id,
            String code,
            String name,
            Instant createdAt,
            Instant updatedAt

    ) {

        public static DepartmentResponse from(
                Department department
        ) {

            return new DepartmentResponse(
                    department.getId(),
                    department.getCode(),
                    department.getName(),
                    department.getCreatedAt(),
                    department.getUpdatedAt()
            );
        }
    }
}