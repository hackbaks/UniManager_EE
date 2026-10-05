package com.unimanager.ejb.calcul;

import com.unimanager.ejb.entity.Bulletin;
import com.unimanager.ejb.entity.Decision;
import com.unimanager.ejb.entity.SessionNote;
import lombok.Value;

import java.util.*;
import java.util.function.Function;

/**
 * Taux de réussite à partir des bulletins annuels. Pour un étudiant ayant passé le rattrapage,
 * seul le résultat de rattrapage est retenu. Sont « réussis » : Admis et Admis avec dette.
 */
public final class Reussite {

    private Reussite() {
    }

    @Value
    public static class Stat implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        String libelle;
        long total;
        long admis;
        long admisAvecDette;
        long redoublants;
        long ajournes;

        public long getReussites() {
            return admis + admisAvecDette;
        }

        /** Pourcentage arrondi à 0,1 ; 0 si aucun étudiant. */
        public double getTaux() {
            return total == 0 ? 0 : Math.round(getReussites() * 1000.0 / total) / 10.0;
        }
    }

    /** Un bulletin annuel par étudiant : le rattrapage prime sur la session normale. */
    public static List<Bulletin> retenus(List<Bulletin> annuels) {
        Map<Long, Bulletin> parEtudiant = new LinkedHashMap<>();
        for (Bulletin b : annuels) {
            parEtudiant.merge(b.getEtudiant().getId(), b,
                    (a, n) -> n.getSession() == SessionNote.RATTRAPAGE ? n : a);
        }
        return new ArrayList<>(parEtudiant.values());
    }

    /** Regroupe par clé (classe, filière...) en conservant l'ordre alphabétique des libellés. */
    public static List<Stat> parGroupe(List<Bulletin> retenus, Function<Bulletin, String> cle) {
        Map<String, long[]> map = new TreeMap<>();
        for (Bulletin b : retenus) {
            long[] c = map.computeIfAbsent(cle.apply(b), k -> new long[5]);
            c[0]++;
            switch (b.getDecision()) {
                case ADMIS -> c[1]++;
                case ADMIS_AVEC_DETTE -> c[2]++;
                case REDOUBLE -> c[3]++;
                default -> c[4]++;
            }
        }
        List<Stat> result = new ArrayList<>();
        map.forEach((k, c) -> result.add(new Stat(k, c[0], c[1], c[2], c[3], c[4])));
        return result;
    }

    public static Stat global(List<Bulletin> retenus) {
        List<Stat> g = parGroupe(retenus, b -> "Global");
        return g.isEmpty() ? new Stat("Global", 0, 0, 0, 0, 0) : g.get(0);
    }

    public static boolean reussi(Decision d) {
        return d != null && d.isReussite();
    }
}
