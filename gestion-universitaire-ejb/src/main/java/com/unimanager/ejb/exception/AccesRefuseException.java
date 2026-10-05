package com.unimanager.ejb.exception;

import jakarta.ejb.ApplicationException;

/**
 * Accès refusé par une règle métier (ex. un étudiant qui consulte les données d'un autre).
 * Exception applicative : elle traverse les EJB sans être encapsulée et se traduit en HTTP 403.
 */
@ApplicationException(rollback = true)
public class AccesRefuseException extends BusinessException {
    private static final long serialVersionUID = 1L;

    public AccesRefuseException(String message) {
        super(message);
    }
}
