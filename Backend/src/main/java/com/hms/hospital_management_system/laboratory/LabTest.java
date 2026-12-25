package com.hms.hospital_management_system.laboratory;

import com.hms.hospital_management_system.common.BaseDocument;

import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "lab_tests")
public class LabTest extends BaseDocument {

    private String code;
    private String name;
    private int priceLkr;

    protected LabTest() {
    }

    public LabTest(
            String code,
            String name,
            int priceLkr
    ) {
        this.code = code;
        this.name = name;
        this.priceLkr = priceLkr;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getPriceLkr() {
        return priceLkr;
    }
}