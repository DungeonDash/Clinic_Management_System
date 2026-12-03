package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@org.springframework.stereotype.Service
public class Service {

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   PatientRepository patientRepository,
                   PasswordEncoder passwordEncoder,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    public boolean validateToken(String token, String role) {
        return tokenService.validateToken(token, role);
    }

    public ResponseEntity<Map<String, Object>> validateAdmin(Admin credentials) {
        Admin admin = adminRepository.findByUsername(credentials.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!passwordEncoder.matches(credentials.getPassword(), admin.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Login successful");
        response.put("token", tokenService.generateToken(admin.getUsername(), "admin"));
        response.put("username", admin.getUsername());
        return ResponseEntity.ok(response);
    }

    public List<Doctor> filterDoctor(String name, String time, String specialty) {
        return doctorService.filterDoctorsByNameSpecialtyAndTime(name, specialty, time);
    }

    public boolean validatePatient(Patient patient) {
        return !patientRepository.existsByEmail(patient.getEmail())
                && !patientRepository.existsByPhone(patient.getPhone());
    }

    public ResponseEntity<Map<String, Object>> validatePatientLogin(Login credentials) {
        Patient patient = patientRepository.findByEmail(credentials.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(credentials.getPassword(), patient.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Login successful");
        response.put("token", tokenService.generateToken(patient.getEmail(), "patient"));
        response.put("patient", Map.of("id", patient.getId(), "name", patient.getName(), "email", patient.getEmail()));
        return ResponseEntity.ok(response);
    }

    public Map<String, Object> filterPatient(String condition, String doctorName, String token) {
        String patientEmail = tokenService.extractSubject(token);
        Patient patient = patientRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Patient account not found"));
        List<?> appointments;
        if (doctorName == null || doctorName.isBlank() || "null".equalsIgnoreCase(doctorName)) {
            appointments = patientService.filterByCondition(patient.getId(), condition);
        } else if (condition == null || condition.isBlank() || "null".equalsIgnoreCase(condition)
                || "allAppointments".equalsIgnoreCase(condition) || "all".equalsIgnoreCase(condition)) {
            appointments = patientService.filterByDoctor(patient.getId(), doctorName);
        } else {
            appointments = patientService.filterByDoctorAndCondition(patient.getId(), doctorName, condition);
        }
        return Map.of("appointments", appointments);
    }
}
