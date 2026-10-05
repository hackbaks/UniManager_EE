package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Entity
@Table(name = "parametre_systeme")
@Getter
@Setter
@NoArgsConstructor
public class ParametreSysteme implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @Column(length = 80)
    private String cle;

    @Column(nullable = false, length = 500)
    private String valeur;

    public ParametreSysteme(String cle, String valeur) {
        this.cle = cle;
        this.valeur = valeur;
    }
}
