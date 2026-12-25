package com.hms.hospital_management_system.admission;

import com.hms.hospital_management_system.doctor.Doctor;
import com.hms.hospital_management_system.doctor.DoctorRepository;
import com.hms.hospital_management_system.exception.ResourceNotFoundException;
import com.hms.hospital_management_system.patient.PatientRepository;
import com.hms.hospital_management_system.user.Role;
import com.hms.hospital_management_system.user.User;
import com.hms.hospital_management_system.user.UserRepository;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.PartialIndexFilter;
import org.springframework.data.mongodb.core.query.Criteria;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AdmissionService {

    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final AdmissionRepository admissionRepository;

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    private final MongoTemplate mongoTemplate;

    public AdmissionService(

            WardRepository wardRepository,
            BedRepository bedRepository,
            AdmissionRepository admissionRepository,
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            UserRepository userRepository,
            MongoTemplate mongoTemplate

    ) {

        this.wardRepository = wardRepository;
        this.bedRepository = bedRepository;
        this.admissionRepository = admissionRepository;

        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;

        this.mongoTemplate = mongoTemplate;
    }

    // ================= WARD MANAGEMENT =================

    public WardResponse createWard(

            WardRequest request,
            Authentication authentication

    ) {

        requireRole(currentUser(authentication), Role.ADMIN);

        mongoTemplate.indexOps(Ward.class).createIndex(

                new Index()

                        .on("code", Sort.Direction.ASC)

                        .unique()

                        .named("unique_ward_code")
        );

        Ward ward = new Ward(

                request.code()
                        .trim()
                        .toUpperCase(Locale.ROOT),

                request.name().trim()
        );

        try {

            return WardResponse.from(
                    wardRepository.save(ward)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ward code already exists."
            );
        }
    }

    public List<WardResponse> getAllWards() {

        return wardRepository

                .findAll(Sort.by("name").ascending())

                .stream()

                .map(WardResponse::from)

                .toList();
    }

    // ================= BED MANAGEMENT =================

    public BedResponse createBed(

            BedRequest request,
            Authentication authentication

    ) {

        requireRole(currentUser(authentication), Role.ADMIN);

        Ward ward = findWard(request.wardId().trim());

        mongoTemplate.indexOps(Bed.class).createIndex(

                new Index()

                        .on("wardId", Sort.Direction.ASC)

                        .on("bedNumber", Sort.Direction.ASC)

                        .unique()

                        .named("unique_ward_bed_number")
        );

        Bed bed = new Bed(

                ward.getId(),

                request.bedNumber()
                        .trim()
                        .toUpperCase(Locale.ROOT)
        );

        try {

            return BedResponse.from(

                    bedRepository.save(bed),

                    false
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bed number already exists in this ward."
            );
        }
    }

    public List<BedResponse> getBeds(String wardId) {

        findWard(wardId);

        List<Bed> beds = bedRepository

                .findByWardIdOrderByBedNumberAsc(wardId);

        if (beds.isEmpty()) {

            return List.of();
        }

        List<String> bedIds = beds

                .stream()

                .map(Bed::getId)

                .toList();

        Set<String> occupiedBedIds = admissionRepository

                .findByStatusAndBedIdIn(

                        Admission.Status.ADMITTED,

                        bedIds
                )

                .stream()

                .map(Admission::getBedId)

                .collect(Collectors.toSet());

        return beds

                .stream()

                .map(bed -> BedResponse.from(

                        bed,

                        occupiedBedIds.contains(bed.getId())
                ))

                .toList();
    }

    // ================= PATIENT ADMISSION =================

    public AdmissionResponse admitPatient(

            AdmissionRequest request,
            Authentication authentication

    ) {

        User user = currentUser(authentication);

        requireRole(

                user,
                Role.ADMIN,
                Role.RECEPTIONIST
        );

        String patientId = request.patientId().trim();

        if (!patientRepository.existsById(patientId)) {

            throw new ResourceNotFoundException("Patient");
        }

        Doctor doctor = doctorRepository

                .findById(request.doctorId().trim())

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Doctor"
                        )
                );

        User doctorUser = userRepository

                .findById(doctor.getUserId())

                .orElseThrow(

                        () -> new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Doctor account unavailable."
                        )
                );

        if (!doctorUser.isEnabled()

                || doctorUser.getRole() != Role.DOCTOR) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Doctor account unavailable."
            );
        }

        Bed bed = findBed(request.bedId().trim());

        findWard(bed.getWardId());

        Admission admission = new Admission();

        admission.admit(

                patientId,
                doctor.getId(),
                bed.getWardId(),
                bed.getId(),
                user.getUsername()
        );

        return saveAdmission(admission);
    }

    // ================= ADMISSION RETRIEVAL =================

    public AdmissionResponse getAdmission(

            String id,
            Authentication authentication

    ) {

        return AdmissionResponse.from(

                findAccessibleAdmission(

                        id,

                        currentUser(authentication)
                )
        );
    }

    public AdmissionPage getAllAdmissions(

            String patientId,
            int page,
            int size,
            Authentication authentication

    ) {

        User user = currentUser(authentication);

        requireRole(

                user,
                Role.ADMIN,
                Role.RECEPTIONIST,
                Role.DOCTOR
        );

        if (patientId != null) {

            patientId = patientId.trim();

            if (patientId.isEmpty()) {

                patientId = null;
            }
        }

        Pageable pageable = createPageable(page, size);

        Page<Admission> result;

        if (user.getRole() == Role.DOCTOR) {

            String doctorId = findDoctorProfile(user).getId();

            if (patientId == null) {

                result = admissionRepository.findByDoctorId(
                        doctorId,
                        pageable
                );

            } else {

                result = admissionRepository
                        .findByDoctorIdAndPatientId(

                                doctorId,
                                patientId,
                                pageable
                        );
            }

        } else {

            if (patientId == null) {

                result = admissionRepository.findAll(
                        pageable
                );

            } else {

                result = admissionRepository.findByPatientId(
                        patientId,
                        pageable
                );
            }
        }

        return AdmissionPage.from(result);
    }

    // ================= BED TRANSFER =================

    public AdmissionResponse transferPatient(

            String admissionId,
            TransferRequest request,
            Authentication authentication

    ) {

        User user = currentUser(authentication);

        requireRole(

                user,
                Role.ADMIN,
                Role.RECEPTIONIST
        );

        Admission admission = findAdmission(admissionId);

        requireActiveAdmission(admission);

        Bed newBed = findBed(request.bedId().trim());

        findWard(newBed.getWardId());

        if (newBed.getId().equals(admission.getBedId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Patient is already assigned to this bed."
            );
        }

        if (admission.getTransfers().size() >= 200) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Transfer history limit reached."
            );
        }

        admission.transferTo(

                newBed.getWardId(),
                newBed.getId(),
                user.getUsername()
        );

        return saveAdmission(admission);
    }

    // ================= PATIENT DISCHARGE =================

    public AdmissionResponse dischargePatient(

            String admissionId,
            Authentication authentication

    ) {

        User user = currentUser(authentication);

        requireRole(user, Role.DOCTOR);

        Admission admission = findAccessibleAdmission(

                admissionId,
                user
        );

        requireActiveAdmission(admission);

        admission.discharge(user.getUsername());

        return saveAdmission(admission);
    }

    // ================= DATABASE CONSTRAINTS =================

    private void ensureAdmissionIndexes() {

        // A bed can belong to only one active admission.

        mongoTemplate.indexOps(Admission.class).createIndex(

                new Index()

                        .on("bedId", Sort.Direction.ASC)

                        .unique()

                        .named("unique_active_admission_bed")

                        .partial(

                                PartialIndexFilter.of(

                                        Criteria.where("status")

                                                .is("ADMITTED")
                                )
                        )
        );

        // A patient cannot have two active admissions.

        mongoTemplate.indexOps(Admission.class).createIndex(

                new Index()

                        .on("patientId", Sort.Direction.ASC)

                        .unique()

                        .named("unique_active_admission_patient")

                        .partial(

                                PartialIndexFilter.of(

                                        Criteria.where("status")

                                                .is("ADMITTED")
                                )
                        )
        );
    }

    private AdmissionResponse saveAdmission(

            Admission admission

    ) {

        ensureAdmissionIndexes();

        try {

            return AdmissionResponse.from(

                    admissionRepository.save(admission)
            );

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bed occupied or patient already admitted."
            );

        } catch (OptimisticLockingFailureException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Admission changed. Refresh and retry."
            );
        }
    }

    // ================= HELPER METHODS =================

    private Ward findWard(String id) {

        return wardRepository.findById(id)

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Ward"
                        )
                );
    }

    private Bed findBed(String id) {

        return bedRepository.findById(id)

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Bed"
                        )
                );
    }

    private Admission findAdmission(String id) {

        return admissionRepository.findById(id)

                .orElseThrow(

                        () -> new ResourceNotFoundException(
                                "Admission"
                        )
                );
    }

    private Admission findAccessibleAdmission(

            String id,
            User user

    ) {

        requireRole(

                user,
                Role.ADMIN,
                Role.RECEPTIONIST,
                Role.DOCTOR
        );

        Admission admission = findAdmission(id);

        if (user.getRole() == Role.DOCTOR) {

            Doctor doctor = findDoctorProfile(user);

            if (!doctor.getId().equals(
                    admission.getDoctorId()
            )) {

                throw new ResourceNotFoundException(
                        "Admission"
                );
            }
        }

        return admission;
    }

    private Doctor findDoctorProfile(User user) {

        return doctorRepository.findByUserId(user.getId())

                .orElseThrow(

                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Doctor profile required."
                        )
                );
    }

    private User currentUser(Authentication authentication) {

        return userRepository

                .findByUsername(authentication.getName())

                .filter(User::isEnabled)

                .filter(user -> authentication

                        .getAuthorities()

                        .stream()

                        .anyMatch(authority ->

                                authority.getAuthority().equals(

                                        "ROLE_" + user.getRole().name()
                                )
                        )
                )

                .orElseThrow(

                        () -> new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "User account unavailable."
                        )
                );
    }

    private void requireRole(User user, Role... roles) {

        boolean permitted = Arrays.stream(roles)

                .anyMatch(role -> role == user.getRole());

        if (!permitted) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied."
            );
        }
    }

    private void requireActiveAdmission(Admission admission) {

        if (admission.getStatus()
                != Admission.Status.ADMITTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Admission is no longer active."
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

                Sort.by("admittedAt").descending()
                        .and(Sort.by("id"))
        );
    }

    // ================= REQUEST DTOs =================

    public record WardRequest(

            @NotBlank
            @Pattern(regexp = "[A-Za-z0-9_-]{2,20}")
            String code,

            @NotBlank
            @Size(max = 100)
            String name

    ) {}

    public record BedRequest(

            @NotBlank
            @Size(max = 80)
            String wardId,

            @NotBlank
            @Pattern(regexp = "[A-Za-z0-9_-]{1,20}")
            String bedNumber

    ) {}

    public record AdmissionRequest(

            @NotBlank
            @Size(max = 80)
            String patientId,

            @NotBlank
            @Size(max = 80)
            String doctorId,

            @NotBlank
            @Size(max = 80)
            String bedId

    ) {}

    public record TransferRequest(

            @NotBlank
            @Size(max = 80)
            String bedId

    ) {}

    // ================= RESPONSE DTOs =================

    public record WardResponse(

            String id,
            String code,
            String name

    ) {

        public static WardResponse from(Ward ward) {

            return new WardResponse(

                    ward.getId(),
                    ward.getCode(),
                    ward.getName()
            );
        }
    }

    public record BedResponse(

            String id,
            String wardId,
            String bedNumber,
            String status

    ) {

        public static BedResponse from(

                Bed bed,
        boolean occupied

        ) {

            return new BedResponse(

                    bed.getId(),
                    bed.getWardId(),
                    bed.getBedNumber(),

                    occupied ? "OCCUPIED" : "AVAILABLE"
            );
        }
    }

    public record AdmissionResponse(

            String id,
            String patientId,
            String doctorId,
            String wardId,
            String bedId,
            Admission.Status status,

            Instant admittedAt,
            Instant dischargedAt,

            String admittedBy,
            String dischargedBy,

            List<Admission.Transfer> transfers,

            Instant createdAt,
            Instant updatedAt

    ) {

        public static AdmissionResponse from(

                Admission admission

        ) {

            return new AdmissionResponse(

                    admission.getId(),
                    admission.getPatientId(),
                    admission.getDoctorId(),
                    admission.getWardId(),
                    admission.getBedId(),
                    admission.getStatus(),

                    admission.getAdmittedAt(),
                    admission.getDischargedAt(),

                    admission.getAdmittedBy(),
                    admission.getDischargedBy(),

                    admission.getTransfers(),

                    admission.getCreatedAt(),
                    admission.getUpdatedAt()
            );
        }
    }

    public record AdmissionPage(

            List<AdmissionResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages

    ) {

        public static AdmissionPage from(

                Page<Admission> result

        ) {

            return new AdmissionPage(

                    result.getContent()

                            .stream()

                            .map(AdmissionResponse::from)

                            .toList(),

                    result.getNumber(),
                    result.getSize(),
                    result.getTotalElements(),
                    result.getTotalPages()
            );
        }
    }
}