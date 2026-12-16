package com.hms.hospital_management_system.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ResourceNotFoundException
        extends ResponseStatusException {

    public ResourceNotFoundException(String resource) {
        super(
                HttpStatus.NOT_FOUND,
                resource + " not found."
        );
    }
}