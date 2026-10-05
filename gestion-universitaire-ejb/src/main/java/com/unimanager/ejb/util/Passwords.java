package com.unimanager.ejb.util;

import org.mindrot.jbcrypt.BCrypt;

import java.security.SecureRandom;

/** Hash BCrypt ($2a$) compatible avec le modular-crypt-mapper du jdbc-realm Elytron. */
public final class Passwords {

    private static final int COST = 12;
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private Passwords() {
    }

    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(COST));
    }

    public static boolean verify(String plain, String hash) {
        if (plain == null || hash == null || !hash.startsWith("$2")) {
            return false;
        }
        try {
            return BCrypt.checkpw(plain, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Politique : 8 à 72 caractères, au moins une lettre et un chiffre. @throws BusinessException sinon */
    public static void verifierPolitique(String mdp) {
        if (mdp == null || mdp.length() < 8 || mdp.length() > 72) {
            throw new com.unimanager.ejb.exception.BusinessException("Le mot de passe doit contenir entre 8 et 72 caractères");
        }
        boolean lettre = mdp.chars().anyMatch(Character::isLetter);
        boolean chiffre = mdp.chars().anyMatch(Character::isDigit);
        if (!lettre || !chiffre) {
            throw new com.unimanager.ejb.exception.BusinessException("Le mot de passe doit contenir au moins une lettre et un chiffre");
        }
    }

    /** Jeton aléatoire (256 bits) pour les liens de réinitialisation. */
    public static String generateToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    /** Empreinte SHA-256 hexadécimale (le jeton en clair n'est jamais stocké). */
    public static String sha256(String s) {
        try {
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Mot de passe temporaire aléatoire (sans caractères ambigus). */
    public static String generateTemporary() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
