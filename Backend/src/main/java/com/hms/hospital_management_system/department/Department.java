package com.hms.hospital_management_system.department;

import com.hms.hospital_management_system.common.BaseDocument;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "departments")
public class Department extends BaseDocument {

    private String code;
    private String name;

    public Department() {
    }

    public void updateDetails(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}