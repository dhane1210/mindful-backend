package com.project.mindful.scheduling.internal.config;

import com.project.mindful.scheduling.internal.services.HospitalDirectoryCache;
import com.project.mindful.scheduling.internal.models.Hospital;
import com.project.mindful.scheduling.internal.repositories.HospitalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

// HospitalDataLoader.java
@Component
@Order(0)
@RequiredArgsConstructor
public class HospitalDataLoader implements CommandLineRunner {

    private final HospitalDirectoryCache directoryCache;
    private final HospitalRepository hospitalRepository;

    @Override
    public void run(String... args) throws Exception {
        if (hospitalRepository.count() == 0) {
            List<Hospital> defaultHospitals = List.of(
                    Hospital.builder()
                            .name("General Hospital")
                            .address("123 Main Street, City Center")
                            .contactNumber("+1-555-0123")
                            .website("https://generalhospital.example.com")
                            .build(),
                    Hospital.builder()
                            .name("Community Health Center")
                            .address("456 Oak Avenue, Downtown")
                            .contactNumber("+1-555-0456")
                            .website("https://communityhealth.example.com")
                            .build(),
                    Hospital.builder()
                            .name("Mental Wellness Institute")
                            .address("789 Pine Road, West District")
                            .contactNumber("+1-555-0789")
                            .website("https://mentalwellness.example.com")
                            .build()
            );

            hospitalRepository.saveAll(defaultHospitals);
            directoryCache.invalidateAfterCommit();
            System.out.println("✅ Default hospitals created");
        }
    }
}