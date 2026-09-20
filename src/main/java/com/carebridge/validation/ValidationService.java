package com.carebridge.validation;

import com.carebridge.exception.ValidationException;

public class ValidationService {

    // =========================================================
    // VALIDATE ID
    // =========================================================

    public void validateId(
            int id,
            String fieldName) {

        if (id <= 0) {

            throw new ValidationException(
                    fieldName
                            + " must be greater than 0."
            );
        }
    }


    // =========================================================
    // VALIDATE REQUIRED TEXT
    // =========================================================

    public void validateRequired(
            String value,
            String fieldName) {

        if (value == null ||
                value.trim().isEmpty()) {

            throw new ValidationException(
                    fieldName
                            + " cannot be empty."
            );
        }
    }


    // =========================================================
    // VALIDATE TEXT LENGTH
    // =========================================================

    public void validateLength(
            String value,
            String fieldName,
            int maxLength) {

        if (value != null &&
                value.length() > maxLength) {

            throw new ValidationException(
                    fieldName
                            + " cannot exceed "
                            + maxLength
                            + " characters."
            );
        }
    }


    // =========================================================
    // VALIDATE NAME
    // =========================================================

    public void validateName(String name) {

        validateRequired(
                name,
                "Name"
        );

        if (name.trim().length() < 2) {

            throw new ValidationException(
                    "Name must contain at least 2 characters."
            );
        }
    }


    // =========================================================
    // VALIDATE EMAIL
    // =========================================================

    public void validateEmail(String email) {

        validateRequired(
                email,
                "Email"
        );

        if (!email.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            throw new ValidationException(
                    "Invalid email address."
            );
        }
    }


    // =========================================================
    // VALIDATE PHONE
    // =========================================================

    public void validatePhone(String phone) {

        validateRequired(
                phone,
                "Emergency contact"
        );

        if (!phone.matches(
                "[0-9+()\\- ]{7,20}")) {

            throw new ValidationException(
                    "Invalid emergency contact number."
            );
        }
    }
}