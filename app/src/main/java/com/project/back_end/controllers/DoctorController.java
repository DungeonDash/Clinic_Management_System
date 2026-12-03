package com.project.back_end.controllers;

import com.project.back_end.DTO.Login;
import com.project.back_end.DTO.DoctorAvailabilityUpdate;
import com.project.back_end.DTO.DoctorProfileUpdate;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;
    private final TokenService tokenService;

    public DoctorController(DoctorService doctorService, Service service, TokenService tokenService) {
        this.doctorService = doctorService;
        this.service = service;
        this.tokenService = tokenService;
    }

    @GetMapping("/availability/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<?> getDoctorAvailability(@PathVariable String user,
                                                   @PathVariable Long doctorId,
                                                   @PathVariable String date,
                                                   @PathVariable String token) {
        if (!service.validateToken(token, user)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired token"));
        }
        return ResponseEntity.ok(Map.of("availableTimes", doctorService.getDoctorAvailability(doctorId, LocalDate.parse(date))));
    }

    @GetMapping("/profile/{token}")
    public ResponseEntity<?> getOwnProfile(@PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        return ResponseEntity.ok(Map.of("doctor", doctorService.getDoctorProfile(tokenService.extractSubject(token))));
    }

    @PutMapping("/profile/{token}")
    public ResponseEntity<?> updateOwnProfile(@Valid @RequestBody DoctorProfileUpdate request,
                                              @PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        Doctor updated = doctorService.updateOwnProfile(tokenService.extractSubject(token), request);
        return ResponseEntity.ok(Map.of("message", "Profile updated successfully", "doctor", updated));
    }

    @PutMapping("/availability/{token}")
    public ResponseEntity<?> updateOwnAvailability(@Valid @RequestBody DoctorAvailabilityUpdate request,
                                                   @PathVariable String token) {
        if (!service.validateToken(token, "doctor")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired doctor token"));
        }
        Doctor updated = doctorService.updateOwnAvailability(
                tokenService.extractSubject(token), request.getAvailableTimes());
        return ResponseEntity.ok(Map.of("message", "Availability updated successfully", "availableTimes", updated.getAvailableTimes()));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctor() {
        return ResponseEntity.ok(Map.of("doctors", doctorService.getDoctors()));
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, Object>> saveDoctor(@Valid @RequestBody Doctor doctor,
                                                          @PathVariable String token) {
        if (!service.validateToken(token, "admin")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired admin token"));
        }
        int result = doctorService.saveDoctor(doctor);
        if (result == 1) return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Doctor added successfully"));
        if (result == -1) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "A doctor with this email or phone already exists"));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Unable to save doctor"));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> doctorLogin(@Valid @RequestBody Login login) {
        return ResponseEntity.ok(doctorService.validateDoctor(login));
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, Object>> updateDoctor(@Valid @RequestBody Doctor doctor,
                                                            @PathVariable String token) {
        if (!service.validateToken(token, "admin")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired admin token"));
        }
        int result = doctorService.updateDoctor(doctor);
        if (result == 1) return ResponseEntity.ok(Map.of("message", "Doctor updated successfully"));
        if (result == 0) return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", "Email or phone already belongs to another doctor"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Doctor not found"));
    }

    @DeleteMapping("/{doctorId}/{token}")
    public ResponseEntity<Map<String, Object>> deleteDoctor(@PathVariable Long doctorId,
                                                            @PathVariable String token) {
        if (!service.validateToken(token, "admin")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid or expired admin token"));
        }
        int result = doctorService.deleteDoctor(doctorId);
        if (result == 1) return ResponseEntity.ok(Map.of("message", "Doctor and associated appointments deleted successfully"));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Doctor not found"));
    }

    @GetMapping("/filter/{name}/{time}/{specialty}")
    public ResponseEntity<Map<String, Object>> filter(@PathVariable String name,
                                                      @PathVariable String time,
                                                      @PathVariable String specialty) {
        List<Doctor> doctors = service.filterDoctor(name, time, specialty);
        Map<String, Object> response = new HashMap<>();
        response.put("doctors", doctors);
        return ResponseEntity.ok(response);
    }
}
