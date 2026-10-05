package com.unimanager.web.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Fonctions EL de mise en forme (java.time n'est pas géré par fmt:formatDate). */
public final class Fmt {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Fmt() {
    }

    public static String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    public static String datetime(LocalDateTime d) {
        return d == null ? "" : d.format(DATE_HEURE);
    }

    /** 1 250 000 (séparateur de milliers = espace) */
    public static String money(BigDecimal v) {
        if (v == null) return "0";
        DecimalFormatSymbols s = DecimalFormatSymbols.getInstance(Locale.FRANCE);
        s.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.##", s).format(v);
    }

    public static String money(Number v) {
        return v == null ? "0" : money(new BigDecimal(v.toString()));
    }
}
