package com.carebridge.exception;

public class CarePlanNotFoundException extends RuntimeException {

    public CarePlanNotFoundException(int carePlanId) {
        super("Care plan not found with ID: " + carePlanId);
    }
}