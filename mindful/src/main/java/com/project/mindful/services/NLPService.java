package com.project.mindful.services;

import com.project.mindful.dtos.NLPResultDto;
import com.project.mindful.enums.MentalState;

public interface NLPService {
    void savePrediction(NLPResultDto dto);
    MentalState predictConditionFromText(String text);
}
