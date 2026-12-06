// DoctorHospital.java (Many-to-Many relationship)
package com.project.mindful.models;

import com.project.mindful.accounts.internal.models.User;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "doctor_hospitals")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorHospital {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "doctor_id", nullable = false)
    private User doctor;

    @ManyToOne
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;
}