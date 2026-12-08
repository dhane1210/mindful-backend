package com.project.mindful.scheduling;

import com.project.mindful.scheduling.internal.services.HospitalDirectoryCache;
import com.project.mindful.scheduling.internal.dtos.CreateAppointmentRequest;
import com.project.mindful.scheduling.internal.dtos.CreateAvailabilityRequest;
import com.project.mindful.scheduling.internal.models.Hospital;
import com.project.mindful.scheduling.internal.services.AppointmentService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Component
@Profile("demo")
@ConditionalOnProperty(name = "mindful.demo.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DemoScheduling {
    private static final String CLINIC = "Mindful Demo - Silver Fern Clinic";

    private final HospitalDirectoryCache directoryCache;
    private final EntityManager entities;
    private final AppointmentService appointments;

    public int existingClinicCount() {
        return entities.createQuery("from Hospital where name = :name", Hospital.class)
                .setParameter("name", CLINIC).getResultList().size();
    }

    public Long seedClinic() {
        Hospital clinic = Hospital.builder().name(CLINIC).address("18 Paper Birch Lane, fictional Bellmere")
                .contactNumber("+1-202-555-0142").website("https://silver-fern.example").build();
        entities.persist(clinic);
        directoryCache.invalidateAfterCommit();
        return clinic.getId();
    }

    public void seedAppointments(Long clinicId, Long doctorId, Long patientId) {
        appointments.addHospitalToDoctor(doctorId, clinicId);
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).truncatedTo(ChronoUnit.HOURS);
        long bookedSlot = appointments.createAvailabilitySlot(doctorId, slot(clinicId, start)).getId();
        appointments.createAvailabilitySlot(doctorId, slot(clinicId, start.plusHours(1)));
        var request = new CreateAppointmentRequest();
        request.setDoctorId(doctorId);
        request.setHospitalId(clinicId);
        request.setAvailabilitySlotId(bookedSlot);
        request.setReason("Discuss a manageable evening routine.");
        appointments.createAppointment(request, patientId);
    }

    private CreateAvailabilityRequest slot(Long clinicId, LocalDateTime start) {
        var request = new CreateAvailabilityRequest();
        request.setHospitalId(clinicId);
        request.setStartTime(start);
        request.setEndTime(start.plusMinutes(30));
        return request;
    }
}
