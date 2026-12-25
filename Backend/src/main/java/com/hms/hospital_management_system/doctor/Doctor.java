package com.hms.hospital_management_system.doctor;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "doctors")
public class Doctor extends BaseDocument {

    private String userId;
    private String departmentId;
    private String fullName;
    private String specialization;
    private String qualification;
    private int consultationFeeLkr;
    private boolean available;

    public Doctor() {
    }

    public void updateDetails(
            String userId,
            String departmentId,
            String fullName,
            String specialization,
            String qualification,
            int consultationFeeLkr,
            boolean available
    ) {

        this.userId = userId;
        this.departmentId = departmentId;
        this.fullName = fullName;
        this.specialization = specialization;
        this.qualification = qualification;
        this.consultationFeeLkr = consultationFeeLkr;
        this.available = available;
    }

    public String getUserId() {
        return userId;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSpecialization() {
        return specialization;
    }

    public String getQualification() {
        return qualification;
    }

    public int getConsultationFeeLkr() {
        return consultationFeeLkr;
    }

    public boolean isAvailable() {
        return available;
    }
}