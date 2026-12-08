// HospitalDto.java
package com.project.mindful.scheduling.internal.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HospitalDto {
    private Long id;
    private String name;
    private String address;
    private String contactNumber;
    private String website;
}