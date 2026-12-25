package com.hms.hospital_management_system.appointment;

import com.hms.hospital_management_system.appointment.AppointmentService.*;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {

        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> bookAppointment(

            @Valid @RequestBody AppointmentRequest request

    ) {

        AppointmentResponse appointment =
                service.bookAppointment(request);

        return ResponseEntity.created(

                URI.create(
                        "/api/v1/appointments/" + appointment.id()
                )

        ).body(appointment);
    }

    @GetMapping
    public AppointmentPage getAllAppointments(

            @RequestParam(
                    name = "doctorId",
                    required = false
            )
            String doctorId,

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

        return service.getAllAppointments(
                doctorId,
                patientId,
                page,
                size,
                authentication
        );
    }

    @GetMapping("/{id}")
    public AppointmentResponse getAppointmentById(

            @PathVariable("id") String id,

            Authentication authentication

    ) {

        return service.getAppointmentById(
                id,
                authentication
        );
    }

    @GetMapping("/slots")
    public AvailableSlotsResponse getAvailableSlots(

            @RequestParam("doctorId") String doctorId,

            @RequestParam("date")
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate date,

            Authentication authentication

    ) {

        return service.getAvailableSlots(
                doctorId,
                date,
                authentication
        );
    }

    @PutMapping("/{id}/reschedule")
    public AppointmentResponse rescheduleAppointment(

            @PathVariable("id") String id,

            @Valid @RequestBody RescheduleRequest request

    ) {

        return service.rescheduleAppointment(id, request);
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancelAppointment(

            @PathVariable("id") String id

    ) {

        return service.cancelAppointment(id);
    }

    @PatchMapping("/{id}/complete")
    public AppointmentResponse completeAppointment(

            @PathVariable("id") String id,

            Authentication authentication

    ) {

        return service.completeAppointment(
                id,
                authentication
        );
    }
}