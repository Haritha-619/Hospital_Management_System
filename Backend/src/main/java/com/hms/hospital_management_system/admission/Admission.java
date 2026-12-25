package com.hms.hospital_management_system.admission;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "admissions")
public class Admission extends BaseDocument {

    private String patientId;
    private String doctorId;

    private String wardId;
    private String bedId;

    private Status status;

    private Instant admittedAt;
    private Instant dischargedAt;

    private String admittedBy;
    private String dischargedBy;

    private List<Transfer> transfers =
            new ArrayList<>();

    @Version
    private Long version;

    public Admission() {
    }

    public void admit(

            String patientId,
            String doctorId,
            String wardId,
            String bedId,
            String admittedBy

    ) {

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.wardId = wardId;
        this.bedId = bedId;
        this.admittedBy = admittedBy;

        this.status = Status.ADMITTED;
        this.admittedAt = Instant.now();
    }

    public void transferTo(

            String newWardId,
            String newBedId,
            String transferredBy

    ) {

        transfers.add(

                new Transfer(
                        this.wardId,
                        this.bedId,
                        newWardId,
                        newBedId,
                        transferredBy,
                        Instant.now()
                )
        );

        this.wardId = newWardId;
        this.bedId = newBedId;
    }

    public void discharge(String dischargedBy) {

        this.status = Status.DISCHARGED;

        this.dischargedAt = Instant.now();

        this.dischargedBy = dischargedBy;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getWardId() {
        return wardId;
    }

    public String getBedId() {
        return bedId;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getAdmittedAt() {
        return admittedAt;
    }

    public Instant getDischargedAt() {
        return dischargedAt;
    }

    public String getAdmittedBy() {
        return admittedBy;
    }

    public String getDischargedBy() {
        return dischargedBy;
    }

    public List<Transfer> getTransfers() {

        return List.copyOf(transfers);
    }

    public enum Status {

        ADMITTED,
        DISCHARGED
    }

    public record Transfer(

            String previousWardId,
            String previousBedId,
            String newWardId,
            String newBedId,
            String transferredBy,
            Instant transferredAt

    ) {}
}