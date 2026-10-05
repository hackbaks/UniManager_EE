package com.unimanager.ejb.mdb;

import com.unimanager.ejb.service.MailService;
import com.unimanager.ejb.service.NotificationInterneService;
import com.unimanager.ejb.service.NotificationService;
import com.unimanager.ejb.service.ReportService;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.inject.Inject;
import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Notification (topic JMS) -> MDB -> notification interne + email.
 * Ex. : paiement effectué -> reçu PDF en pièce jointe.
 */
@PermitAll
@MessageDriven(name = "NotificationMDB", activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = NotificationService.TOPIC_NOTIFICATION),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Topic"),
        @ActivationConfigProperty(propertyName = "subscriptionDurability", propertyValue = "Durable"),
        @ActivationConfigProperty(propertyName = "clientId", propertyValue = "unimanager"),
        @ActivationConfigProperty(propertyName = "subscriptionName", propertyValue = "unimanager-notifications")
})
public class NotificationMDB implements MessageListener {

    private static final Logger LOG = Logger.getLogger(NotificationMDB.class.getName());

    @Inject
    private MailService mail;
    @Inject
    private ReportService reports;
    @Inject
    private NotificationInterneService internes;

    @Override
    public void onMessage(Message message) {
        try {
            MapMessage m = (MapMessage) message;
            String type = m.getString("type");
            byte[] piece = null;
            String nomPiece = null;
            if (NotificationService.TYPE_RECU_PAIEMENT.equals(type) && m.itemExists("refId")) {
                piece = reports.recuPdf(m.getLong("refId"));
                nomPiece = "recu-" + m.getLong("refId") + ".pdf";
            }
            if (m.itemExists("login")) {
                internes.creer(m.getString("login"), m.getString("subject"), m.getString("body"));
            }
            mail.envoyer(m.getString("to"), m.getString("subject"), m.getString("body"), nomPiece, piece);
        } catch (JMSException | ClassCastException e) {
            LOG.log(Level.SEVERE, "Notification invalide, ignorée", e);
        }
    }
}
