package com.project.mindful.services.impl;

import com.project.mindful.dtos.AppointmentDto;
import com.project.mindful.repositories.AppointmentRepository;
import com.project.mindful.services.AppointmentService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepo;
    private final ModelMapper mapper;

    @Override
    public List<AppointmentDto> getAppointmentsForUser(Long userId) {
        return appointmentRepo.findByUserId(userId)
                .stream().map(a -> mapper.map(a, AppointmentDto.class))
                .toList();
    }
}
