package com.project.back_end.services;

import com.project.back_end.models.Prescription;
import com.project.back_end.repo.PrescriptionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository) {
        this.prescriptionRepository = prescriptionRepository;
    }

    public Prescription savePrescription(Prescription prescription) {
        if (prescriptionRepository.existsByAppointmentId(prescription.getAppointmentId())) {
            throw new IllegalStateException("A prescription already exists for this appointment");
        }
        return prescriptionRepository.save(prescription);
    }

    public List<Prescription> getPrescription(Long appointmentId) {
        return prescriptionRepository.findByAppointmentId(appointmentId);
    }
}
