package com.unimanager.ejb.mdb;

import com.unimanager.ejb.service.BulletinGenerationService;
import com.unimanager.ejb.service.NotificationService;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.inject.Inject;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.TextMessage;

import java.util.logging.Logger;

/**
 * Directeur valide -> message JMS -> MDB -> génération PDF -> envoi email.
 * Une exception provoque le rollback puis la redistribution du message (puis DLQ après N essais).
 */
@PermitAll
@MessageDriven(name = "BulletinGeneratorMDB", activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = NotificationService.QUEUE_BULLETIN),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue"),
        @ActivationConfigProperty(propertyName = "acknowledgeMode", propertyValue = "Auto-acknowledge")
})
public class BulletinGeneratorMDB implements MessageListener {

    private static final Logger LOG = Logger.getLogger(BulletinGeneratorMDB.class.getName());

    @Inject
    private BulletinGenerationService service;

    @Override
    public void onMessage(Message message) {
        try {
            Long bulletinId = Long.valueOf(((TextMessage) message).getText());
            LOG.info("Génération du bulletin " + bulletinId);
            service.traiter(bulletinId);
        } catch (JMSException | ClassCastException | NumberFormatException e) {
            // message illisible : inutile de le redistribuer
            LOG.severe("Message de bulletin invalide, ignoré : " + e);
        }
    }
}
