package com.hms.hospital_management_system.laboratory;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "lab_orders")
public class LabOrder extends BaseDocument {

    public enum Status {
        REQUESTED,
        SAMPLE_COLLECTED,
        COMPLETED,
        CANCELLED
    }

    private String appointmentId;
    private String patientId;
    private String doctorId;

    private String testId;
    private String testCode;
    private String testName;
    private int priceLkr;

    private Status status;

    private String result;

    private String requestedBy;
    private String collectedBy;
    private String completedBy;
    private String cancelledBy;

    private Instant requestedAt;
    private Instant collectedAt;
    private Instant completedAt;
    private Instant cancelledAt;

    @Version
    private Long version;

    protected LabOrder() {
    }

    public LabOrder(
            String appointmentId,
            String patientId,
            String doctorId,
            LabTest test,
            String requestedBy
    ) {

        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;

        this.testId = test.getId();
        this.testCode = test.getCode();
        this.testName = test.getName();
        this.priceLkr = test.getPriceLkr();

        this.requestedBy = requestedBy;
        this.requestedAt = Instant.now();

        this.status = Status.REQUESTED;
    }

    public void collectSample(String username) {

        this.status = Status.SAMPLE_COLLECTED;
        this.collectedBy = username;
        this.collectedAt = Instant.now();
    }

    public void complete(
            String result,
            String username
    ) {

        this.result = result;
        this.status = Status.COMPLETED;
        this.completedBy = username;
        this.completedAt = Instant.now();
    }

    public void cancel(String username) {

        this.status = Status.CANCELLED;
        this.cancelledBy = username;
        this.cancelledAt = Instant.now();
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getTestId() {
        return testId;
    }

    public String getTestCode() {
        return testCode;
    }

    public String getTestName() {
        return testName;
    }

    public int getPriceLkr() {
        return priceLkr;
    }

    public Status getStatus() {
        return status;
    }

    public String getResult() {
        return result;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public String getCollectedBy() {
        return collectedBy;
    }

    public String getCompletedBy() {
        return completedBy;
    }

    public String getCancelledBy() {
        return cancelledBy;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }
}