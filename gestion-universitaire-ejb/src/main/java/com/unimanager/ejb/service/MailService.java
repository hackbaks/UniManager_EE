package com.unimanager.ejb.service;

import com.unimanager.ejb.config.ConfigurationSystem;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Envoi d'emails via la session mail WildFly (JNDI java:jboss/mail/UniManager).
 * Appelé par les MDB (aucun utilisateur connecté) : @PermitAll.
 */
@Stateless
@PermitAll
public class MailService {

    public static final String MAIL_JNDI = "java:jboss/mail/UniManager";
    private static final Logger LOG = Logger.getLogger(MailService.class.getName());

    @Inject
    private ConfigurationSystem config;

    /** @return true si le message a été remis au serveur SMTP */
    public boolean envoyer(String destinataire, String sujet, String corps, String nomPieceJointe, byte[] pieceJointe) {
        if (destinataire == null || destinataire.isBlank()) {
            return false;
        }
        Session session;
        try {
            session = (Session) new InitialContext().lookup(MAIL_JNDI);
        } catch (NamingException e) {
            LOG.log(Level.WARNING, "Session mail {0} introuvable : email non envoyé à {1}", new Object[]{MAIL_JNDI, destinataire});
            return false;
        }
        try {
            MimeMessage msg = new MimeMessage(session);
            msg.setFrom(new InternetAddress(config.get(ConfigurationSystem.MAIL_EXPEDITEUR)));
            msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinataire, false));
            msg.setSubject(sujet, "UTF-8");
            if (pieceJointe == null) {
                msg.setText(corps, "UTF-8");
            } else {
                Multipart mp = new MimeMultipart();
                MimeBodyPart text = new MimeBodyPart();
                text.setText(corps, "UTF-8");
                mp.addBodyPart(text);
                MimeBodyPart pj = new MimeBodyPart();
                pj.setDataHandler(new jakarta.activation.DataHandler(new ByteArrayDataSource(pieceJointe, "application/pdf")));
                pj.setFileName(nomPieceJointe);
                mp.addBodyPart(pj);
                msg.setContent(mp);
            }
            Transport.send(msg);
            return true;
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Échec d'envoi de l'email à " + destinataire, e);
            return false;
        }
    }
}
