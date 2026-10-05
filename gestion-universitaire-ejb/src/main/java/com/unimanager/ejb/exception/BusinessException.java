package com.unimanager.ejb.exception;

import jakarta.ejb.ApplicationException;

/** Erreur métier : remonte telle quelle au client (pas d'EJBException) et annule la transaction. */
@ApplicationException(rollback = true)
public class BusinessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
