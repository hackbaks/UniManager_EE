package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Contenu PDF du bulletin, séparé pour ne pas alourdir les requêtes sur Bulletin. */
@Entity
@Table(name = "bulletin_pdf")
@Getter
@Setter
public class BulletinPdf extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @OneToOne(optional = false)
    @JoinColumn(name = "bulletin_id", nullable = false, unique = true)
    private Bulletin bulletin;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] contenu;
}
