package com.project.mindful.scheduling;

import com.project.mindful.scheduling.internal.repositories.AvailabilitySlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DoctorAvailability {
    private final AvailabilitySlotRepository slots;

    public Set<Long> doctorIdsWithFutureSlots() {
        return Set.copyOf(slots.findDoctorIdsWithFutureSlots());
    }
}
