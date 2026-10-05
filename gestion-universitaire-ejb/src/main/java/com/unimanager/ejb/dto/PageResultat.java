package com.unimanager.ejb.dto;

import lombok.Value;

import java.io.Serializable;
import java.util.List;

/** Une page de résultats avec le total, pour les listes paginées. */
@Value
public class PageResultat<T> implements Serializable {
    private static final long serialVersionUID = 1L;
    List<T> elements;
    long total;
    /** numéro de page, à partir de 1 */
    int page;
    int taille;

    public int getNbPages() {
        return (int) Math.max(1, (total + taille - 1) / taille);
    }

    public boolean isPrecedente() {
        return page > 1;
    }

    public boolean isSuivante() {
        return page < getNbPages();
    }
}
