package com.hms.hospital_management_system.doctor;

import com.hms.hospital_management_system.department.DepartmentRepository;
import com.hms.hospital_management_system.exception.ResourceNotFoundException;
import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;

import jakarta.validation.constraints.*;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public DoctorService(
            DoctorRepository doctorRepository,
            DepartmentRepository departmentRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate
    ) {

        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public DoctorResponse createDoctor(DoctorRequest request) {

        Doctor doctor = new Doctor();

        return saveDoctor(doctor, request);
    }

    public DoctorResponse getDoctorById(String id) {

        return DoctorResponse.from(findDoctor(id));
    }

    public DoctorPage getAllDoctors(
            String departmentId,
            int page,
            int size
    ) {

        Pageable pageable = createPageable(page, size);

        Page<Doctor> result;

        if (departmentId == null || departmentId.isBlank()) {

            result = doctorRepository.findAll(pageable);

        } else {

            result = doctorRepository.findByDepartmentId(
                    departmentId.trim(),
                    pageable
            );
        }

        return DoctorPage.from(result);
    }

    public DoctorPage searchDoctors(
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

        return DoctorPage.from(
                doctorRepository
                        .findByFullNameContainingIgnoreCaseOrSpecializationContainingIgnoreCase(
                                keyword,
                                keyword,
                                createPageable(page, size)
                        )
        );
    }

    public DoctorResponse updateDoctor(
            String id,
            DoctorRequest request
    ) {

        Doctor doctor = findDoctor(id);

        if (!doctor.getUserId().equals(request.userId().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Doctor login account cannot be changed."
            );
        }

        return saveDoctor(doctor, request);
    }

    private Doctor findDoctor(String id) {

        return doctorRepository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Doctor"
                        )
                );
    }

    private DoctorResponse saveDoctor(
            Doctor doctor,
            DoctorRequest request
    ) {

        String departmentId = request.departmentId().trim();
        String userId = request.userId().trim();

        if (!departmentRepository.existsById(departmentId)) {

            throw new ResourceNotFoundException("Department");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "User"
                        )
                );

        if (user.getRole() != Role.DOCTOR || !user.isEnabled()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An enabled DOCTOR account is required."
            );
        }

        doctor.updateDetails(

                userId,
                departmentId,
                request.fullName().trim(),
                request.specialization().trim(),
                request.qualification().trim(),
                request.consultationFeeLkr(),
                request.available()
        );

        // One doctor profile per login account
        mongoTemplate.indexOps(Doctor.class).createIndex(
                new Index()
                        .on("userId", Sort.Direction.ASC)
                        .unique()
        );

        try {

            return DoctorResponse.from(
                    doctorRepository.save(doctor)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Doctor profile already exists for this user."
            );
        }
    }

    private Pageable createPageable(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters."
            );
        }

        return PageRequest.of(
                page,
                size,
                Sort.by("fullName").ascending()
                        .and(Sort.by("id"))
        );
    }

    public record DoctorRequest(

            @NotBlank
            @Size(max = 80)
            String userId,

            @NotBlank
            @Size(max = 80)
            String departmentId,

            @NotBlank
            @Size(max = 120)
            String fullName,

            @NotBlank
            @Size(max = 100)
            String specialization,

            @NotBlank
            @Size(max = 150)
            String qualification,

            @NotNull
            @Min(0)
            @Max(1000000)
            Integer consultationFeeLkr,

            @NotNull
            Boolean available

    ) {}

    public record DoctorResponse(

            String id,
            String userId,
            String departmentId,
            String fullName,
            String specialization,
            String qualification,
            int consultationFeeLkr,
            boolean available,
            Instant createdAt,
            Instant updatedAt

    ) {

        public static DoctorResponse from(Doctor doctor) {

            return new DoctorResponse(

                    doctor.getId(),
                    doctor.getUserId(),
                    doctor.getDepartmentId(),
                    doctor.getFullName(),
                    doctor.getSpecialization(),
                    doctor.getQualification(),
                    doctor.getConsultationFeeLkr(),
                    doctor.isAvailable(),
                    doctor.getCreatedAt(),
                    doctor.getUpdatedAt()
            );
        }
    }

    public record DoctorPage(

            List<DoctorResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {

        public static DoctorPage from(Page<Doctor> result) {

            return new DoctorPage(

                    result.getContent()
                            .stream()
                            .map(DoctorResponse::from)
                            .toList(),

                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }
    }
}