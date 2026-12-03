package com.project.back_end.services;

import com.project.back_end.DTO.Login;
import com.project.back_end.DTO.DoctorProfileUpdate;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService,
                         PasswordEncoder passwordEncoder) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) return List.of();
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        List<String> available = doctor.getAvailableTimes() == null ? List.of() : doctor.getAvailableTimes();
        var appointments = appointmentRepository.findByDoctor_IdAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
                doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay().minusNanos(1));
        var bookedStarts = appointments.stream()
                .filter(a -> a.getStatus() == null || a.getStatus() == 0)
                .map(a -> a.getAppointmentTime() == null ? null : a.getAppointmentTime().toLocalTime())
                .toList();
        LocalTime now = LocalTime.now();
        return available.stream().filter(slot -> {
            try {
                LocalTime start = parseSlotStart(slot);
                boolean alreadyBooked = bookedStarts.contains(start);
                boolean alreadyStartedToday = date.equals(LocalDate.now()) && !start.isAfter(now);
                return !alreadyBooked && !alreadyStartedToday;
            } catch (RuntimeException ex) {
                return false;
            }
        }).toList();
    }

    @Transactional
    public int saveDoctor(Doctor doctor) {
        if (doctorRepository.existsByEmail(doctor.getEmail()) || doctorRepository.existsByPhone(doctor.getPhone())) {
            return -1;
        }
        doctor.setAvailableTimes(validateAndNormalizeSlots(
                doctor.getAvailableTimes() == null ? List.of() : doctor.getAvailableTimes()));
        doctor.setPassword(passwordEncoder.encode(doctor.getPassword()));
        doctorRepository.save(doctor);
        return 1;
    }

    @Transactional
    public int updateDoctor(Doctor request) {
        if (request.getId() == null) return -1;
        Doctor existing = doctorRepository.findByIdForUpdate(request.getId()).orElse(null);
        if (existing == null) return -1;

        if (request.getEmail() != null && !request.getEmail().equalsIgnoreCase(existing.getEmail())
                && doctorRepository.existsByEmail(request.getEmail())) return 0;
        if (request.getPhone() != null && !request.getPhone().equals(existing.getPhone())
                && doctorRepository.existsByPhone(request.getPhone())) return 0;

        if (request.getName() != null) existing.setName(request.getName());
        if (request.getSpecialty() != null) existing.setSpecialty(request.getSpecialty());
        if (request.getEmail() != null) existing.setEmail(request.getEmail());
        if (request.getPhone() != null) existing.setPhone(request.getPhone());
        if (request.getAvailableTimes() != null) {
            existing.setAvailableTimes(validateAndNormalizeSlots(request.getAvailableTimes()));
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        doctorRepository.save(existing);
        return 1;
    }


    @Transactional(readOnly = true)
    public Doctor getDoctorProfile(String doctorEmail) {
        return doctorRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor account was not found"));
    }

    @Transactional
    public Doctor updateOwnProfile(String doctorEmail, DoctorProfileUpdate request) {
        Doctor doctor = doctorRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor account was not found"));
        if (!doctor.getPhone().equals(request.getPhone()) && doctorRepository.existsByPhone(request.getPhone())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone number already belongs to another doctor");
        }
        doctor.setName(request.getName().trim());
        doctor.setSpecialty(request.getSpecialty().trim());
        doctor.setPhone(request.getPhone().trim());
        return doctorRepository.save(doctor);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Doctor updateOwnAvailability(String doctorEmail, List<String> requestedSlots) {
        Doctor doctor = doctorRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor account was not found"));
        doctor = doctorRepository.findByIdForUpdate(doctor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor account was not found"));
        if (requestedSlots == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Available times must be provided");
        }

        List<String> normalizedSlots = validateAndNormalizeSlots(requestedSlots);
        List<LocalTime> starts = normalizedSlots.stream().map(this::parseSlotStart).sorted().toList();

        List<com.project.back_end.models.Appointment> bookedAppointments =
                appointmentRepository.findByDoctor_IdAndStatusAndAppointmentTimeAfterOrderByAppointmentTimeAsc(
                        doctor.getId(), 0, LocalDateTime.now());
        for (com.project.back_end.models.Appointment appointment : bookedAppointments) {
            String bookedSlot = appointment.getAppointmentTime().toLocalTime().toString().substring(0, 5);
            boolean stillAvailable = starts.stream().anyMatch(start -> start.toString().equals(bookedSlot));
            if (!stillAvailable) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Availability cannot be removed because a future appointment is already booked in one of those slots");
            }
        }

        doctor.setAvailableTimes(normalizedSlots);
        return doctorRepository.save(doctor);
    }

    private List<String> validateAndNormalizeSlots(List<String> requestedSlots) {
        List<String> normalized = requestedSlots.stream()
                .map(this::normalizeAndValidateSlot)
                .distinct()
                .toList();
        if (normalized.size() != requestedSlots.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Available time slots must be unique");
        }
        List<LocalTime> starts = normalized.stream().map(this::parseSlotStart).sorted().toList();
        for (int i = 1; i < starts.size(); i++) {
            if (starts.get(i).isBefore(starts.get(i - 1).plusHours(1))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Available time slots must not overlap");
            }
        }
        // JPA manages this collection and may mutate it during flush; keep it mutable.
        return new ArrayList<>(normalized);
    }

    private String normalizeAndValidateSlot(String slot) {
        if (slot == null || slot.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Available time slots cannot be blank");
        }
        String[] parts = slot.split("-");
        if (parts.length != 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Time slots must use HH:mm-HH:mm format");
        }
        LocalTime start;
        LocalTime end;
        try {
            start = LocalTime.parse(parts[0].trim());
            end = LocalTime.parse(parts[1].trim());
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Time slots must use 24-hour HH:mm format");
        }
        if (Duration.between(start, end).toMinutes() != 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each availability slot must be exactly one hour");
        }
        return start.toString().substring(0, 5) + " - " + end.toString().substring(0, 5);
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    @Transactional
    public int deleteDoctor(Long doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) return -1;
        // The checked-in implementation notes require doctor deletion to remove associated appointments.
        appointmentRepository.deleteAllByDoctorId(doctorId);
        doctorRepository.delete(doctor);
        return 1;
    }

    public Map<String, Object> validateDoctor(Login login) {
        Doctor doctor = doctorRepository.findByEmail(login.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(login.getPassword(), doctor.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return Map.of("message", "Login successful", "token", tokenService.generateToken(doctor.getEmail(), "doctor"));
    }

    @Transactional(readOnly = true)
    public List<Doctor> findDoctorByName(String name) {
        if (name == null || name.isBlank() || "null".equalsIgnoreCase(name)) return doctorRepository.findAll();
        return doctorRepository.findByNameContainingIgnoreCase(name);
    }

    public List<Doctor> filterDoctorsByNameSpecialtyAndTime(String name, String specialty, String time) {
        List<Doctor> doctors = doctorRepository.findAll();
        if (name != null && !name.isBlank() && !"null".equalsIgnoreCase(name)) {
            doctors = doctors.stream().filter(d -> d.getName().toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))).toList();
        }
        if (specialty != null && !specialty.isBlank() && !"null".equalsIgnoreCase(specialty)) {
            doctors = doctors.stream().filter(d -> d.getSpecialty() != null && d.getSpecialty().equalsIgnoreCase(specialty)).toList();
        }
        if (time != null && !time.isBlank() && !"null".equalsIgnoreCase(time)) {
            doctors = filterDoctorByTime(doctors, time);
        }
        return doctors;
    }

    public List<Doctor> filterDoctorByTime(List<Doctor> doctors, String period) {
        String normalized = period.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("AM") && !normalized.equals("PM")) return doctors;
        return doctors.stream().filter(doctor -> doctor.getAvailableTimes() != null
                && doctor.getAvailableTimes().stream().anyMatch(slot -> isInPeriod(slot, normalized))).toList();
    }

    public List<Doctor> filterDoctorByNameAndTime(String name, String time) {
        return filterDoctorByTime(findDoctorByName(name), time);
    }

    public List<Doctor> filterDoctorByNameAndSpecialty(String name, String specialty) {
        if (name == null || name.isBlank() || "null".equalsIgnoreCase(name)) {
            return specialty == null || specialty.isBlank() || "null".equalsIgnoreCase(specialty)
                    ? doctorRepository.findAll() : doctorRepository.findBySpecialtyIgnoreCase(specialty);
        }
        if (specialty == null || specialty.isBlank() || "null".equalsIgnoreCase(specialty)) {
            return doctorRepository.findByNameContainingIgnoreCase(name);
        }
        return doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty);
    }

    public List<Doctor> filterDoctorByTimeAndSpecialty(String time, String specialty) {
        List<Doctor> doctors = specialty == null || specialty.isBlank() || "null".equalsIgnoreCase(specialty)
                ? doctorRepository.findAll() : doctorRepository.findBySpecialtyIgnoreCase(specialty);
        return filterDoctorByTime(doctors, time);
    }

    public List<Doctor> filterDoctorBySpecialty(String specialty) {
        if (specialty == null || specialty.isBlank() || "null".equalsIgnoreCase(specialty)) return doctorRepository.findAll();
        return doctorRepository.findBySpecialtyIgnoreCase(specialty);
    }

    public List<Doctor> filterDoctorsByTime(String time) {
        return filterDoctorByTime(doctorRepository.findAll(), time);
    }

    private boolean isInPeriod(String slot, String period) {
        try {
            LocalTime start = parseSlotStart(slot);
            return "AM".equals(period) ? start.getHour() < 12 : start.getHour() >= 12;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private LocalTime parseSlotStart(String slot) {
        String start = slot.split("-")[0].trim().toUpperCase(Locale.ROOT);
        if (start.endsWith(" AM") || start.endsWith(" PM")) {
            return LocalTime.parse(start, java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        }
        try {
            return LocalTime.parse(start);
        } catch (DateTimeParseException ex) {
            return LocalTime.parse(start, java.time.format.DateTimeFormatter.ofPattern("h:mm a", Locale.US));
        }
    }
}
