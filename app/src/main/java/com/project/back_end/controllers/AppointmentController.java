package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.Service;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("${api.path}appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final Service service;

    public AppointmentController(AppointmentService appointmentService, Service service) {
        this.appointmentService = appointmentService;
        this.service = service;
    }

    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<?> getAppointments(@PathVariable String date,
                                             @PathVariable String patientName,
                                             @PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        return ResponseEntity.ok(Map.of("appointments", appointmentService.getAppointmentsForDoctor(date, patientName, token)));
    }

    // Patient and status are assigned server-side; validate the appointment time and doctor in the service.
    @PostMapping("/{token}")
    public ResponseEntity<Map<String, Object>> bookAppointment(@RequestBody Appointment appointment,
                                                               @PathVariable String token) {
        if (!service.validateToken(token, "patient")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired patient token"));
        }
        int result = appointmentService.bookAppointment(appointment, token);
        if (result == 1) return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Appointment booked successfully"));
        if (result == 0) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "The selected appointment slot is unavailable"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Patient or doctor not found"));
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, Object>> updateAppointment(@RequestBody Appointment appointment,
                                                                 @PathVariable String token) {
        if (!service.validateToken(token, "patient")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired patient token"));
        }
        int result = appointmentService.updateAppointment(appointment, token);
        if (result == 1) return ResponseEntity.ok(Map.of("message", "Appointment updated successfully"));
        if (result == 0) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Appointment cannot be updated because the slot is unavailable or completed"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found or does not belong to this patient"));
    }

    @DeleteMapping("/{appointmentId}/{token}")
    public ResponseEntity<Map<String, Object>> cancelAppointment(@PathVariable Long appointmentId,
                                                                 @PathVariable String token) {
        if (!service.validateToken(token, "patient")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired patient token"));
        }
        int result = appointmentService.cancelAppointment(appointmentId, token);
        if (result == 1) return ResponseEntity.ok(Map.of("message", "Appointment cancelled successfully"));
        if (result == 0) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Completed appointments cannot be cancelled"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found or does not belong to this patient"));
    }
}
