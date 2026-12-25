package com.hms.hospital_management_system.admission;

import com.hms.hospital_management_system.common.BaseDocument;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "wards")
public class Ward extends BaseDocument {

    private String code;
    private String name;

    public Ward() {
    }

    public Ward(String code, String name) {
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