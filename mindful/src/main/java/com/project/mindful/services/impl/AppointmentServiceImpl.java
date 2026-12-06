package com.project.mindful.services.impl;

import com.project.mindful.dtos.*;
import com.project.mindful.enums.AppointmentStatus;
import com.project.mindful.models.*;
import com.project.mindful.accounts.internal.models.User;
import com.project.mindful.repositories.*;
import com.project.mindful.accounts.internal.repositories.UserRepository;
import com.project.mindful.services.AppointmentService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.project.mindful.accounts.internal.enums.Role;
import com.project.mindful.accounts.internal.enums.UserStatus;
import java.time.LocalDateTime;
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentDto createAppointment(CreateAppointmentRequest request, Long callerId) {
        if (request.getDoctorId() == null || request.getHospitalId() == null || request.getAvailabilitySlotId() == null) {
            throw error(HttpStatus.BAD_REQUEST);
        }
        User doctor = lockDoctor(request.getDoctorId());
        User patient = userRepository.findById(callerId).orElseThrow(() -> error(HttpStatus.UNAUTHORIZED));
        AvailabilitySlot slot = availabilitySlotRepository.findById(request.getAvailabilitySlotId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));
        Hospital hospital = slot.getHospital();
        if (!slot.getDoctor().getId().equals(doctor.getId()) || !hospital.getId().equals(request.getHospitalId())
                || !doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospital.getId())
                || (request.getScheduledAt() != null && !request.getScheduledAt().equals(slot.getStartTime()))) {
            throw error(HttpStatus.BAD_REQUEST);
        }
        if (!slot.getStartTime().isAfter(LocalDateTime.now()) || !Boolean.TRUE.equals(slot.getIsAvailable())
                || slot.getAppointment() != null || appointmentRepo.hasReservationOverlap(
                        doctor.getId(), slot.getStartTime(), slot.getEndTime())) {
            throw error(HttpStatus.CONFLICT);
        }

        Appointment appointment = Appointment.builder()
                .doctor(doctor)
                .user(patient)
                .hospital(hospital)
                .availabilitySlot(slot)
                .scheduledAt(slot.getStartTime())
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AppointmentDto updateAppointmentStatus(Long appointmentId, UpdateAppointmentStatusRequest request, Long callerId) {
        User doctor = lockDoctor(callerId);
        Appointment appointment = appointmentRepo.findById(appointmentId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));
        if (!appointment.getDoctor().getId().equals(callerId)) {
            throw error(HttpStatus.FORBIDDEN);
        }

        AppointmentStatus current = appointment.getStatus();
        AppointmentStatus next = request.getStatus();
        if (next == null) {
            throw error(HttpStatus.BAD_REQUEST);
        }
        if (current == next) {
            return convertToAppointmentDto(appointment);
        }
        AvailabilitySlot slot = appointment.getAvailabilitySlot();
        LocalDateTime end = slot == null ? appointment.getScheduledAt() : slot.getEndTime();
        boolean allowed = switch (current) {
            case PENDING -> next == AppointmentStatus.CONFIRMED || next == AppointmentStatus.CANCELLED;
            case CONFIRMED -> next == AppointmentStatus.CANCELLED
                    || ((next == AppointmentStatus.COMPLETED || next == AppointmentStatus.NO_SHOW)
                    && !LocalDateTime.now().isBefore(end));
            default -> false;
        };
        if (!allowed) {
            throw error(HttpStatus.CONFLICT);
        }
        appointment.setStatus(next);
        appointment.setNotes(request.getNotes());
        if (next == AppointmentStatus.CANCELLED && slot != null) {
            appointment.setAvailabilitySlot(null);
            slot.setIsAvailable(slot.getStartTime().isAfter(LocalDateTime.now())
                    && doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, slot.getHospital().getId()));
        }

        Appointment updatedAppointment = appointmentRepo.save(appointment);
        return convertToAppointmentDto(updatedAppointment);
    }

    @Override
    public List<AvailabilitySlotDto> getDoctorAvailability(Long doctorId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

        return availabilitySlotRepository.findByDoctorAndIsAvailableTrue(doctor)
                .stream().filter(slot -> slot.getStartTime().isAfter(LocalDateTime.now())).map(this::convertToAvailabilitySlotDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilitySlotDto createAvailabilitySlot(User doctor, CreateAvailabilityRequest request) {
        doctor = lockDoctor(doctor.getId());
        if (request.getHospitalId() == null || request.getStartTime() == null || request.getEndTime() == null
                || !request.getStartTime().isAfter(LocalDateTime.now())
                || !request.getEndTime().isAfter(request.getStartTime())) {
            throw error(HttpStatus.BAD_REQUEST);
        }
        Hospital hospital = hospitalRepository.findById(request.getHospitalId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));
        if (!doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospital.getId())) {
            throw error(HttpStatus.BAD_REQUEST);
        }
        if (availabilitySlotRepository.existsByDoctorAndStartTimeLessThanAndEndTimeGreaterThan(
                doctor, request.getEndTime(), request.getStartTime())) {
            throw error(HttpStatus.CONFLICT);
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteAvailabilitySlot(Long slotId, User doctor) {
        doctor = lockDoctor(doctor.getId());
        AvailabilitySlot slot = availabilitySlotRepository.findById(slotId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

        if (!slot.getDoctor().getId().equals(doctor.getId())) {
            throw error(HttpStatus.FORBIDDEN);
        }

        // Check if slot has an appointment
        if (slot.getAppointment() != null) {
            throw error(HttpStatus.CONFLICT);
        }

        availabilitySlotRepository.delete(slot);
    }

    @Override
    public List<HospitalDto> getDoctorHospitals(Long doctorId) {
        User doctor = userRepository.findById(doctorId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

        requireActiveDoctor(doctor);
        return doctorHospitalRepository.findByDoctor(doctor)
                .stream().map(dh -> mapper.map(dh.getHospital(), HospitalDto.class))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean addHospitalToDoctor(User doctor, Long hospitalId) {
        doctor = lockDoctor(doctor.getId());
        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean removeHospitalFromDoctor(User doctor, Long hospitalId) {
        doctor = lockDoctor(doctor.getId());
        List<DoctorHospital> associations = doctorHospitalRepository.findByDoctor(doctor);
        DoctorHospital associationToRemove = associations.stream()
                .filter(dh -> dh.getHospital().getId().equals(hospitalId))
                .findFirst()
                .orElse(null);

        if (associationToRemove != null) {
            if (availabilitySlotRepository.existsByDoctorIdAndHospitalIdAndEndTimeAfter(
                    doctor.getId(), hospitalId, LocalDateTime.now())
                    || appointmentRepo.existsByDoctorIdAndHospitalIdAndStatusIn(doctor.getId(), hospitalId,
                            List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED))) {
                throw error(HttpStatus.CONFLICT);
            }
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
        dto.setDoctorName(appointment.getDoctor().getDisplayUsername());
        dto.setUserName(appointment.getUser().getDisplayUsername());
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
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

        Hospital hospital = hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND));

        // Check if doctor works at this hospital
        if (!doctorHospitalRepository.existsByDoctorAndHospitalId(doctor, hospitalId)) {
            throw error(HttpStatus.NOT_FOUND);
        }

        requireActiveDoctor(doctor);
        return availabilitySlotRepository.findAvailableSlots(doctor, hospitalId, LocalDateTime.now())
                .stream().map(this::convertToAvailabilitySlotDto)
                .collect(Collectors.toList());
    }
    private User lockDoctor(Long id) {
        User doctor = userRepository.lockSchedulingDoctor(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND));
        requireActiveDoctor(doctor);
        return doctor;
    }

    private void requireActiveDoctor(User doctor) {
        if (doctor.getRole() != Role.DOCTOR || doctor.getStatus() != UserStatus.ACTIVE) {
            throw error(HttpStatus.FORBIDDEN);
        }
    }

    private ResponseStatusException error(HttpStatus status) {
        return new ResponseStatusException(status);
    }
}
