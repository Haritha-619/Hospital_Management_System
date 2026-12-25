package com.hms.hospital_management_system.medicalrecord;

import com.hms.hospital_management_system.common.BaseDocument;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "medical_records")
public class MedicalRecord extends BaseDocument {

    private String appointmentId;
    private String patientId;
    private String doctorId;

    private String symptoms;
    private String diagnosis;
    private String clinicalNotes;

    private List<Prescription> prescriptions =
            new ArrayList<>();

    private List<Addendum> addenda =
            new ArrayList<>();

    @Version
    private Long version;

    public MedicalRecord() {
    }

    public void createRecord(

            String appointmentId,
            String patientId,
            String doctorId,
            String symptoms,
            String diagnosis,
            String clinicalNotes,
            List<Prescription> prescriptions

    ) {

        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;

        this.symptoms = symptoms;
        this.diagnosis = diagnosis;
        this.clinicalNotes = clinicalNotes;

        this.prescriptions =
                new ArrayList<>(prescriptions);
    }

    public void addAddendum(

            String authorDoctorId,
            String notes

    ) {

        addenda.add(

                new Addendum(
                        authorDoctorId,
                        notes,
                        Instant.now()
                )
        );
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

    public String getSymptoms() {
        return symptoms;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getClinicalNotes() {
        return clinicalNotes;
    }

    public List<Prescription> getPrescriptions() {

        return List.copyOf(prescriptions);
    }

    public List<Addendum> getAddenda() {

        return List.copyOf(addenda);
    }

    public record Prescription(

            @NotBlank
            @Size(max = 150)
            String medicineName,

            @NotBlank
            @Size(max = 100)
            String dosage,

            @NotBlank
            @Size(max = 100)
            String frequency,

            @NotBlank
            @Size(max = 100)
            String duration,

            @Size(max = 300)
            String instructions

    ) {}

    public record Addendum(

            String authorDoctorId,
            String notes,
            Instant recordedAt

    ) {}
}