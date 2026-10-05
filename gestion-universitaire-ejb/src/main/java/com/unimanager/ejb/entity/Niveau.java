package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** Niveau d'études : L1, L2, L3, M1, M2... */
@Entity
@Table(name = "niveau")
@Getter
@Setter
public class Niveau extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(nullable = false, unique = true, length = 10)
    private String code;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String libelle;

    @Min(1)
    @Column(nullable = false)
    private int ordre = 1;
}
