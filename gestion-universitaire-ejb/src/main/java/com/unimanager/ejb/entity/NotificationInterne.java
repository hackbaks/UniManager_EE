package com.unimanager.ejb.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Notification affichée dans l'application (en plus de l'email). */
@Entity
@Table(name = "notification_interne", indexes = @Index(name = "idx_notif_login", columnList = "login, lue"))
@Getter
@Setter
public class NotificationInterne implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String login;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, length = 1500)
    private String message;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(nullable = false)
    private boolean lue;
}
