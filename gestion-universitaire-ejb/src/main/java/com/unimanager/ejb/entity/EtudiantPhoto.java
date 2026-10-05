package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Photo d'identité, stockée à part pour ne pas alourdir les requêtes sur Etudiant. */
@Entity
@Table(name = "etudiant_photo")
@Getter
@Setter
public class EtudiantPhoto extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @OneToOne(optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false, unique = true)
    private Etudiant etudiant;

    @Column(name = "content_type", nullable = false, length = 40)
    private String contentType;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] contenu;
}
