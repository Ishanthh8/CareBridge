package com.carebridge.model;

public class AppointmentTask extends Task {

    private Doctor doctor;
    private String appointmentType;
    private String location;

    public AppointmentTask(
            int taskId,
            String title,
            String description,
            String date,
            String time,
            Doctor doctor,
            String appointmentType,
            String location,
            TaskPriority priority) {

        super(taskId, title, description, date, time, priority);

        this.doctor = doctor;
        this.appointmentType = appointmentType;
        this.location = location;
    }

    public Doctor getDoctor() {
        return doctor;
    }

    public String getAppointmentType() {
        return appointmentType;
    }

    public String getLocation() {
        return location;
    }

    @Override
    public String getTaskType() {
        return "APPOINTMENT";
    }
}