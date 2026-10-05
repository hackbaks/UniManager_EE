package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "filiere")
@Getter
@Setter
public class Filiere extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @NotBlank
    @Column(nullable = false, length = 150)
    private String libelle;
}
