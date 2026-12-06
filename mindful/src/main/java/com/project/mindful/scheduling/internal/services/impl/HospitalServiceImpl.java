// HospitalServiceImpl.java
package com.project.mindful.scheduling.internal.services.impl;

import com.project.mindful.scheduling.internal.services.HospitalDirectoryCache;
import com.project.mindful.scheduling.internal.dtos.HospitalDto;
import com.project.mindful.scheduling.internal.models.Hospital;
import com.project.mindful.scheduling.internal.repositories.HospitalRepository;
import com.project.mindful.scheduling.internal.services.HospitalService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HospitalServiceImpl implements HospitalService {

    private final HospitalDirectoryCache directoryCache;
    private final HospitalRepository hospitalRepository;
    private final ModelMapper modelMapper;

    @Override
    public List<HospitalDto> getAllHospitals() {
        return directoryCache.read(() -> hospitalRepository.findAll().stream()
                .map(hospital -> modelMapper.map(hospital, HospitalDto.class))
                .collect(Collectors.toList()));
    }

    @Override
    public HospitalDto getHospitalById(Long id) {
        Hospital hospital = hospitalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hospital not found"));
        return modelMapper.map(hospital, HospitalDto.class);
    }

    @Override
    public HospitalDto createHospital(HospitalDto hospitalDto) {
        Hospital hospital = modelMapper.map(hospitalDto, Hospital.class);
        Hospital savedHospital = hospitalRepository.save(hospital);
        directoryCache.invalidateAfterCommit();
        return modelMapper.map(savedHospital, HospitalDto.class);
    }

    @Override
    public HospitalDto updateHospital(Long id, HospitalDto hospitalDto) {
        Hospital existingHospital = hospitalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Hospital not found"));

        modelMapper.map(hospitalDto, existingHospital);
        Hospital updatedHospital = hospitalRepository.save(existingHospital);
        directoryCache.invalidateAfterCommit();
        return modelMapper.map(updatedHospital, HospitalDto.class);
    }

    @Override
    public void deleteHospital(Long id) {
        if (!hospitalRepository.existsById(id)) {
            throw new RuntimeException("Hospital not found");
        }
        hospitalRepository.deleteById(id);
        directoryCache.invalidateAfterCommit();
    }
}