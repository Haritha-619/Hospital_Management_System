package com.hms.hospital_management_system.appointment;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "appointments")
public class Appointment extends BaseDocument {

    private String patientId;
    private String doctorId;

    private Instant startAt;

    private int consultationFeeLkr;

    private String reason;

    private Status status;

    @Version
    private Long version;

    public Appointment() {
    }

    public void book(
            String patientId,
            String doctorId,
            Instant startAt,
            int consultationFeeLkr,
            String reason
    ) {

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.startAt = startAt;
        this.consultationFeeLkr = consultationFeeLkr;
        this.reason = reason;
        this.status = Status.BOOKED;
    }

    public void reschedule(Instant startAt) {
        this.startAt = startAt;
    }

    public void cancel() {
        this.status = Status.CANCELLED;
    }

    public void complete() {
        this.status = Status.COMPLETED;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public int getConsultationFeeLkr() {
        return consultationFeeLkr;
    }

    public String getReason() {
        return reason;
    }

    public Status getStatus() {
        return status;
    }

    public enum Status {

        BOOKED,
        CANCELLED,
        COMPLETED
    }
}