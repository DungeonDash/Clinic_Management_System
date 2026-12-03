package com.project.back_end.services;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final TokenService tokenService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              TokenService tokenService) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.tokenService = tokenService;
    }

    /** Returns 1 when booked, 0 when the slot conflicts, and -1 for missing records. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int bookAppointment(Appointment appointment, String patientToken) {
        String patientEmail = tokenService.extractSubject(patientToken);
        Patient patient = patientRepository.findByEmail(patientEmail).orElse(null);
        if (patient == null || appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                || appointment.getAppointmentTime() == null) {
            return -1;
        }

        Doctor doctor = doctorRepository.findByIdForUpdate(appointment.getDoctor().getId()).orElse(null);
        if (doctor == null) return -1;
        if (!isSlotAvailable(doctor, appointment.getAppointmentTime(), null)) return 0;

        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setStatus(0);
        appointmentRepository.save(appointment);
        return 1;
    }

    /** Returns 1 when updated, 0 for an unavailable slot, and -1 when not found/not owned. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int updateAppointment(Appointment request, String patientToken) {
        if (request.getId() == null) return -1;

        String patientEmail = tokenService.extractSubject(patientToken);
        Patient patient = patientRepository.findByEmail(patientEmail).orElse(null);
        Appointment existing = appointmentRepository.findById(request.getId()).orElse(null);
        if (patient == null || existing == null || !existing.getPatient().getId().equals(patient.getId())) {
            return -1;
        }
        if (existing.getStatus() != null && existing.getStatus() == 1) return 0;
        if (request.getDoctor() == null || request.getDoctor().getId() == null
                || request.getAppointmentTime() == null) return -1;

        Doctor doctor = doctorRepository.findByIdForUpdate(request.getDoctor().getId()).orElse(null);
        if (doctor == null || !isSlotAvailable(doctor, request.getAppointmentTime(), existing.getId())) return 0;

        existing.setDoctor(doctor);
        existing.setAppointmentTime(request.getAppointmentTime());
        existing.setStatus(0);
        appointmentRepository.save(existing);
        return 1;
    }

    /** Returns 1 on cancellation and -1 when the appointment is not owned by the caller. */
    @Transactional
    public int cancelAppointment(Long appointmentId, String patientToken) {
        String patientEmail = tokenService.extractSubject(patientToken);
        Patient patient = patientRepository.findByEmail(patientEmail).orElse(null);
        Appointment appointment = appointmentRepository.findById(appointmentId).orElse(null);
        if (patient == null || appointment == null || !appointment.getPatient().getId().equals(patient.getId())) {
            return -1;
        }
        if (appointment.getStatus() != null && appointment.getStatus() == 1) return 0;
        // The current model only defines Scheduled (0) and Completed (1), so cancellation removes the booking.
        appointmentRepository.delete(appointment);
        return 1;
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> getAppointmentsForDoctor(String dateValue, String patientName, String doctorToken) {
        String doctorEmail = tokenService.extractSubject(doctorToken);
        Doctor doctor = doctorRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("Doctor account was not found"));
        LocalDate date = LocalDate.parse(dateValue);
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay().minusNanos(1);

        List<Appointment> appointments;
        if (patientName == null || patientName.isBlank() || "null".equalsIgnoreCase(patientName)) {
            appointments = appointmentRepository.findByDoctor_IdAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
                    doctor.getId(), start, end);
        } else {
            appointments = appointmentRepository.findByDoctor_IdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
                    doctor.getId(), patientName, start, end);
        }
        return appointments.stream().map(AppointmentDTO::new).toList();
    }

    @Transactional
    public boolean changeStatus(Long appointmentId, int status) {
        if (status != 0 && status != 1) return false;
        return appointmentRepository.updateStatus(status, appointmentId) > 0;
    }

    @Transactional(readOnly = true)
    public Optional<Appointment> findById(Long appointmentId) {
        return appointmentRepository.findById(appointmentId);
    }

    @Transactional(readOnly = true)
    public List<Appointment> findByDoctorAndDate(Long doctorId, LocalDate date) {
        return appointmentRepository.findByDoctor_IdAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
                doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay().minusNanos(1));
    }

    private boolean isSlotAvailable(Doctor doctor, LocalDateTime requestedStart, Long ignoredAppointmentId) {
        if (requestedStart.isBefore(LocalDateTime.now())) return false;
        if (!matchesDoctorAvailability(doctor, requestedStart.toLocalTime())) return false;

        LocalDate date = requestedStart.toLocalDate();
        List<Appointment> existingAppointments = findByDoctorAndDate(doctor.getId(), date);
        LocalDateTime requestedEnd = requestedStart.plusHours(1);

        for (Appointment existing : existingAppointments) {
            if (ignoredAppointmentId != null && ignoredAppointmentId.equals(existing.getId())) continue;
            if (existing.getStatus() != null && existing.getStatus() == 1) continue;
            LocalDateTime existingStart = existing.getAppointmentTime();
            if (existingStart == null) continue;
            LocalDateTime existingEnd = existingStart.plusHours(1);
            boolean overlaps = requestedStart.isBefore(existingEnd) && existingStart.isBefore(requestedEnd);
            if (overlaps) return false;
        }
        return true;
    }

    private boolean matchesDoctorAvailability(Doctor doctor, LocalTime requestedTime) {
        if (doctor.getAvailableTimes() == null) return false;
        for (String slot : doctor.getAvailableTimes()) {
            if (slot == null || slot.isBlank()) continue;
            String start = slot.split("-")[0].trim();
            try {
                LocalTime slotStart = parseTime(start);
                if (slotStart.equals(requestedTime)) return true;
            } catch (DateTimeParseException ignored) {
                // Ignore malformed legacy availability values rather than failing the whole booking request.
            }
        }
        return false;
    }

    private LocalTime parseTime(String raw) {
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (normalized.endsWith(" AM") || normalized.endsWith(" PM")) {
            return LocalTime.parse(normalized, java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        }
        return LocalTime.parse(normalized);
    }
}
