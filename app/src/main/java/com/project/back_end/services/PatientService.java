package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository,
                          DoctorRepository doctorRepository,
                          TokenService tokenService,
                          PasswordEncoder passwordEncoder) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public int createPatient(Patient patient) {
        if (patientRepository.existsByEmail(patient.getEmail()) || patientRepository.existsByPhone(patient.getPhone())) {
            return -1;
        }
        patient.setPassword(passwordEncoder.encode(patient.getPassword()));
        patientRepository.save(patient);
        return 1;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> getPatientAppointment(Long patientId) {
        return appointmentRepository.findByPatient_IdOrderByAppointmentTimeAsc(patientId)
                .stream().map(AppointmentDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> getPatientAppointmentsForDoctor(Long patientId, String doctorEmail) {
        var doctor = doctorRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("Doctor account was not found"));
        return appointmentRepository.findByDoctor_IdAndPatient_IdOrderByAppointmentTimeAsc(doctor.getId(), patientId)
                .stream().map(AppointmentDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> filterByCondition(Long patientId, String condition) {
        String normalized = condition == null ? "" : condition.trim().toLowerCase(Locale.ROOT);
        List<Appointment> appointments;

        if (normalized.isBlank() || normalized.equals("null") || normalized.equals("all")
                || normalized.equals("allappointments")) {
            appointments = appointmentRepository.findByPatient_IdOrderByAppointmentTimeAsc(patientId);
        } else if (normalized.equals("scheduled") || normalized.equals("0")) {
            appointments = appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(patientId, 0);
        } else if (normalized.equals("completed") || normalized.equals("1")) {
            appointments = appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(patientId, 1);
        } else if (normalized.equals("future") || normalized.equals("upcoming")) {
            LocalDateTime now = LocalDateTime.now();
            appointments = appointmentRepository.findByPatient_IdOrderByAppointmentTimeAsc(patientId).stream()
                    .filter(a -> a.getStatus() != null && a.getStatus() == 0)
                    .filter(a -> a.getAppointmentTime() != null && !a.getAppointmentTime().isBefore(now))
                    .toList();
        } else if (normalized.equals("past")) {
            LocalDateTime now = LocalDateTime.now();
            appointments = appointmentRepository.findByPatient_IdOrderByAppointmentTimeAsc(patientId).stream()
                    .filter(a -> a.getAppointmentTime() != null && a.getAppointmentTime().isBefore(now))
                    .toList();
        } else {
            throw new IllegalArgumentException("Condition must be past, future, scheduled, completed, or allAppointments");
        }
        return appointments.stream().map(AppointmentDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> filterByDoctor(Long patientId, String doctorName) {
        if (doctorName == null || doctorName.isBlank() || "null".equalsIgnoreCase(doctorName)) {
            return getPatientAppointment(patientId);
        }
        return appointmentRepository.findByDoctor_NameContainingIgnoreCaseAndPatient_IdOrderByAppointmentTimeAsc(
                doctorName, patientId).stream().map(AppointmentDTO::new).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> filterByDoctorAndCondition(Long patientId, String doctorName, String condition) {
        if (doctorName == null || doctorName.isBlank() || "null".equalsIgnoreCase(doctorName)) {
            return filterByCondition(patientId, condition);
        }
        String normalizedName = doctorName.trim().toLowerCase(Locale.ROOT);
        return filterByCondition(patientId, condition).stream()
                .filter(appointment -> appointment.getDoctorName() != null
                        && appointment.getDoctorName().toLowerCase(Locale.ROOT).contains(normalizedName))
                .toList();
    }

    @Transactional(readOnly = true)
    public Patient getPatientDetails(String token) {
        String email = tokenService.extractSubject(token);
        return patientRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Patient account was not found"));
    }

}
