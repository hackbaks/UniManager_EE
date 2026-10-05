package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "role")
@Getter
@Setter
@NoArgsConstructor
public class Role extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @NotBlank
    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String libelle;

    public Role(String code, String libelle) {
        this.code = code;
        this.libelle = libelle;
    }
}
