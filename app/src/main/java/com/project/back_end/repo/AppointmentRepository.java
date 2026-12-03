package com.project.back_end.repo;

import com.project.back_end.models.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctor_IdAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
            Long doctorId, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByDoctor_IdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetweenOrderByAppointmentTimeAsc(
            Long doctorId, String patientName, LocalDateTime start, LocalDateTime end);

    List<Appointment> findByDoctor_IdAndStatusAndAppointmentTimeAfterOrderByAppointmentTimeAsc(
            Long doctorId, Integer status, LocalDateTime after);

    List<Appointment> findByPatient_IdOrderByAppointmentTimeAsc(Long patientId);

    List<Appointment> findByPatient_IdAndStatusOrderByAppointmentTimeAsc(Long patientId, Integer status);

    List<Appointment> findByDoctor_NameContainingIgnoreCaseAndPatient_IdOrderByAppointmentTimeAsc(
            String doctorName, Long patientId);

    List<Appointment> findByDoctor_NameContainingIgnoreCaseAndPatient_IdAndStatusOrderByAppointmentTimeAsc(
            String doctorName, Long patientId, Integer status);

    List<Appointment> findByDoctor_IdAndPatient_IdOrderByAppointmentTimeAsc(Long doctorId, Long patientId);

    @Modifying
    @Transactional
    @Query("delete from Appointment a where a.doctor.id = :doctorId")
    void deleteAllByDoctorId(@Param("doctorId") Long doctorId);

    @Modifying
    @Transactional
    @Query("update Appointment a set a.status = :status where a.id = :id")
    int updateStatus(@Param("status") Integer status, @Param("id") Long id);
}
