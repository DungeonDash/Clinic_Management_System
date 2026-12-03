package com.project.back_end.controllers;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final Service service;
    private final AppointmentService appointmentService;
    private final TokenService tokenService;

    public PrescriptionController(PrescriptionService prescriptionService,
                                  Service service,
                                  AppointmentService appointmentService,
                                  TokenService tokenService) {
        this.prescriptionService = prescriptionService;
        this.service = service;
        this.appointmentService = appointmentService;
        this.tokenService = tokenService;
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, Object>> savePrescription(@Valid @RequestBody Prescription prescription,
                                                                 @PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        Appointment appointment = appointmentService.findById(prescription.getAppointmentId()).orElse(null);
        if (appointment == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found"));
        }
        String doctorEmail = tokenService.extractSubject(token);
        if (!appointment.getDoctor().getEmail().equalsIgnoreCase(doctorEmail)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "You can only prescribe for your own appointments"));
        }
        prescription.setPatientName(appointment.getPatient().getName());
        try {
            prescriptionService.savePrescription(prescription);
            appointmentService.changeStatus(appointment.getId(), 1);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Prescription saved successfully"));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<?> getPrescription(@PathVariable Long appointmentId,
                                             @PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        Appointment appointment = appointmentService.findById(appointmentId).orElse(null);
        if (appointment == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Appointment not found"));
        String doctorEmail = tokenService.extractSubject(token);
        if (!appointment.getDoctor().getEmail().equalsIgnoreCase(doctorEmail)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "You cannot access this prescription"));
        }
        List<Prescription> prescriptions = prescriptionService.getPrescription(appointmentId);
        return ResponseEntity.ok(Map.of("prescription", prescriptions));
    }
}
