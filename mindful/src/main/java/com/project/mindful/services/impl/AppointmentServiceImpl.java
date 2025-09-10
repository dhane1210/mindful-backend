package com.project.mindful.services.impl;

import com.project.mindful.dtos.*;
import com.project.mindful.enums.AppointmentStatus;
import com.project.mindful.models.*;
import com.project.mindful.repositories.*;
import com.project.mindful.services.AppointmentService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepo;
    private final UserRepository userRepository;
    private final HospitalRepository hospitalRepository;
    private final AvailabilitySlotRepository availabilitySlotRepository;
    private final DoctorHospitalRepository doctorHospitalRepository;
    private final ModelMapper mapper;

    @Override
    public List<AppointmentDto> getAppointmentsForUser(Long userId) {
        return appointmentRepo.findByUserId(userId)
                .stream().map(this::convertToAppointmentDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<AppointmentDto> getAppointmentsForDoctor(Long doctorId) {
        return appointmentRepo.findByDoctorId(doctorId)
                .stream().map(this::convertToAppointmentDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AppointmentDto createAppointment(CreateAppointmentRequest request) {
        User doctor = userRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        User patient = userRepository.findById(request.getPatientId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        Hospital hospital = hospitalRepository.findById(request.getHospitalId())
                .orElseThrow(() -> new RuntimeException("Hospital not found"));

        AvailabilitySlot slot = availabilitySlotRepository.findById(request.getAvailabilitySlotId())
                .orElseThrow(() -> new RuntimeException("Availability slot not found"));

        // Check if slot is available
        if (!slot.getIsAvailable()) {
            throw new RuntimeException("This time slot is no longer available");
        }

        // Check if doctor works at this hospital
        if (!doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospital.getId())) {
            throw new RuntimeException("Doctor does not work at this hospital");
        }

        Appointment appointment = Appointment.builder()
                .doctor(doctor)
                .user(patient)
                .hospital(hospital)
                .availabilitySlot(slot)
                .scheduledAt(request.getScheduledAt())
                .reason(request.getReason())
                .status(AppointmentStatus.PENDING)
                .build();

        // Mark slot as unavailable
        slot.setIsAvailable(false);
        availabilitySlotRepository.save(slot);

        Appointment savedAppointment = appointmentRepo.save(appointment);
        return convertToAppointmentDto(savedAppointment);
    }

    @Override
    @Transactional
    public AppointmentDto updateAppointmentStatus(Long appointmentId, UpdateAppointmentStatusRequest request) {
        Appointment appointment = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        appointment.setStatus(request.getStatus());
        appointment.setNotes(request.getNotes());

        // If cancelled, make the time slot available again
        if (request.getStatus() == AppointmentStatus.CANCELLED && appointment.getAvailabilitySlot() != null) {
            AvailabilitySlot slot = appointment.getAvailabilitySlot();
            slot.setIsAvailable(true);
            availabilitySlotRepository.save(slot);
        }

        Appointment updatedAppointment = appointmentRepo.save(appointment);
        return convertToAppointmentDto(updatedAppointment);
    }

    @Override
    public List<AvailabilitySlotDto> getDoctorAvailability(Long doctorId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        return availabilitySlotRepository.findByDoctorAndIsAvailableTrue(doctor)
                .stream().map(this::convertToAvailabilitySlotDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AvailabilitySlotDto createAvailabilitySlot(User doctor, CreateAvailabilityRequest request) {
        Hospital hospital = hospitalRepository.findById(request.getHospitalId())
                .orElseThrow(() -> new RuntimeException("Hospital not found"));

        // Check if doctor works at this hospital
        if (!doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospital.getId())) {
            throw new RuntimeException("Doctor does not work at this hospital");
        }

        // Check for overlapping slots
        List<AvailabilitySlot> existingSlots = availabilitySlotRepository.findByDoctorAndStartTimeBetween(
                doctor, request.getStartTime(), request.getEndTime());

        if (!existingSlots.isEmpty()) {
            throw new RuntimeException("Time slot overlaps with existing availability");
        }

        AvailabilitySlot slot = AvailabilitySlot.builder()
                .doctor(doctor)
                .hospital(hospital)
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .isAvailable(true)
                .build();

        AvailabilitySlot savedSlot = availabilitySlotRepository.save(slot);
        return convertToAvailabilitySlotDto(savedSlot);
    }

    @Override
    @Transactional
    public void deleteAvailabilitySlot(Long slotId, User doctor) {
        AvailabilitySlot slot = availabilitySlotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("Availability slot not found"));

        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw new RuntimeException("Cannot delete another doctor's availability slot");
        }

        // Check if slot has an appointment
        if (slot.getAppointment() != null) {
            throw new RuntimeException("Cannot delete slot with existing appointment");
        }

        availabilitySlotRepository.delete(slot);
    }

    @Override
    public List<HospitalDto> getDoctorHospitals(Long doctorId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        return doctorHospitalRepository.findByDoctor(doctor)
                .stream().map(dh -> mapper.map(dh.getHospital(), HospitalDto.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public boolean addHospitalToDoctor(User doctor, Long hospitalId) {
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new RuntimeException("Hospital not found"));

        // Check if already associated
        if (doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospitalId)) {
            return false;
        }

        DoctorHospital doctorHospital = DoctorHospital.builder()
                .doctor(doctor)
                .hospital(hospital)
                .build();

        doctorHospitalRepository.save(doctorHospital);
        return true;
    }

    @Override
    @Transactional
    public boolean removeHospitalFromDoctor(User doctor, Long hospitalId) {
        List<DoctorHospital> associations = doctorHospitalRepository.findByDoctor(doctor);
        DoctorHospital associationToRemove = associations.stream()
                .filter(dh -> dh.getHospital().getId().equals(hospitalId))
                .findFirst()
                .orElse(null);

        if (associationToRemove != null) {
            doctorHospitalRepository.delete(associationToRemove);
            return true;
        }
        return false;
    }

    @Override
    public AppointmentStatsDto getDoctorAppointmentStats(Long doctorId) {
        AppointmentStatsDto stats = new AppointmentStatsDto();
        stats.setTotalAppointments(appointmentRepo.countByDoctorIdAndStatus(doctorId, null));
        stats.setPendingAppointments(appointmentRepo.countByDoctorIdAndStatus(doctorId, AppointmentStatus.PENDING));
        stats.setConfirmedAppointments(appointmentRepo.countByDoctorIdAndStatus(doctorId, AppointmentStatus.CONFIRMED));
        stats.setCompletedAppointments(appointmentRepo.countByDoctorIdAndStatus(doctorId, AppointmentStatus.COMPLETED));
        stats.setCancelledAppointments(appointmentRepo.countByDoctorIdAndStatus(doctorId, AppointmentStatus.CANCELLED));

        return stats;
    }

    private AppointmentDto convertToAppointmentDto(Appointment appointment) {
        AppointmentDto dto = mapper.map(appointment, AppointmentDto.class);
        dto.setDoctorName(appointment.getDoctor().getUsername());
        dto.setUserName(appointment.getUser().getUsername());
        dto.setHospital(mapper.map(appointment.getHospital(), HospitalDto.class));
        return dto;
    }

    private AvailabilitySlotDto convertToAvailabilitySlotDto(AvailabilitySlot slot) {
        AvailabilitySlotDto dto = mapper.map(slot, AvailabilitySlotDto.class);
        dto.setHospital(mapper.map(slot.getHospital(), HospitalDto.class));
        return dto;
    }

    @Override
    public List<AvailabilitySlotDto> getDoctorAvailabilityForHospital(Long doctorId, Long hospitalId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new RuntimeException("Hospital not found"));

        // Check if doctor works at this hospital
        if (!doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospitalId)) {
            throw new RuntimeException("Doctor does not work at this hospital");
        }

        return availabilitySlotRepository.findByDoctorIdAndHospitalIdAndIsAvailableTrue(doctorId, hospitalId)
                .stream().map(this::convertToAvailabilitySlotDto)
                .collect(Collectors.toList());
    }
}
