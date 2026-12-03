package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Patient;
import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("${api.path}patient")
public class PatientController {

    private final PatientService patientService;
    private final Service service;
    private final TokenService tokenService;

    public PatientController(PatientService patientService, Service service, TokenService tokenService) {
        this.patientService = patientService;
        this.service = service;
        this.tokenService = tokenService;
    }

    @GetMapping("/{token}")
    public ResponseEntity<?> getPatient(@PathVariable String token) {
        if (!service.validateToken(token, "patient")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired patient token"));
        }
        return ResponseEntity.ok(Map.of("patient", patientService.getPatientDetails(token)));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createPatient(@Valid @RequestBody Patient patient) {
        if (!service.validatePatient(patient)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "A patient with this email or phone already exists"));
        }
        int result = patientService.createPatient(patient);
        if (result == 1) return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Patient registered successfully"));
        if (result == -1) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "A patient with this email or phone already exists"));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Unable to register patient"));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody Login login) {
        return service.validatePatientLogin(login);
    }

    @GetMapping("/{id}/{user}/{token}")
    public ResponseEntity<?> getPatientAppointment(@PathVariable Long id,
                                                   @PathVariable String user,
                                                   @PathVariable String token) {
        if (!service.validateToken(token, user)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
        }
        if ("patient".equalsIgnoreCase(user)) {
            Patient authenticatedPatient = patientService.getPatientDetails(token);
            if (!authenticatedPatient.getId().equals(id)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "You cannot access another patient's appointments"));
            }
            return ResponseEntity.ok(Map.of("appointments", patientService.getPatientAppointment(id)));
        }
        if ("doctor".equalsIgnoreCase(user)) {
            return ResponseEntity.ok(Map.of("appointments", patientService.getPatientAppointmentsForDoctor(id, tokenService.extractSubject(token))));
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Unsupported role"));
    }

    @GetMapping("/filter/{condition}/{name}/{token}")
    public ResponseEntity<?> filterPatientAppointment(@PathVariable String condition,
                                                       @PathVariable String name,
                                                       @PathVariable String token) {
        if (!service.validateToken(token, "patient")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired patient token"));
        }
        return ResponseEntity.ok(service.filterPatient(condition, name, token));
    }
}
