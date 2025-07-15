package com.project.mindful.config;

import com.project.mindful.dtos.CommunityDto;
import com.project.mindful.models.Community;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModelMapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration()
                .setSkipNullEnabled(true)
                .setPropertyCondition(Conditions.isNotNull())
                .setAmbiguityIgnored(true)
                .setFieldMatchingEnabled(true)
                .setFieldAccessLevel(org.modelmapper.config.Configuration.AccessLevel.PRIVATE);

        // ✅ Custom mapping: Community.createdBy (User) → CommunityDto.createdBy (Long)
        mapper.typeMap(Community.class, CommunityDto.class)
                .addMappings(m -> m.map(src -> src.getCreatedBy().getId(), CommunityDto::setCreatedBy));

        return mapper;
    }
}
