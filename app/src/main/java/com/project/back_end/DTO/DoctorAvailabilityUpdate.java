package com.project.back_end.DTO;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public class DoctorAvailabilityUpdate {

    @NotNull(message = "Available times must be provided")
    private List<String> availableTimes;

    public DoctorAvailabilityUpdate() {
    }

    public List<String> getAvailableTimes() {
        return availableTimes;
    }

    public void setAvailableTimes(List<String> availableTimes) {
        this.availableTimes = availableTimes;
    }
}
