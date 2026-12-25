package com.hms.hospital_management_system.admission;

import com.hms.hospital_management_system.common.BaseDocument;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "beds")
public class Bed extends BaseDocument {

    private String wardId;
    private String bedNumber;

    public Bed() {
    }

    public Bed(String wardId, String bedNumber) {
        this.wardId = wardId;
        this.bedNumber = bedNumber;
    }

    public String getWardId() {
        return wardId;
    }

    public String getBedNumber() {
        return bedNumber;
    }
}