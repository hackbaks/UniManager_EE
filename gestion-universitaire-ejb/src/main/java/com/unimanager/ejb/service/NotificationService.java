package com.unimanager.ejb.service;

import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.jms.JMSConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.Queue;
import jakarta.jms.Topic;

/**
 * Producteur JMS. Les envois participent à la transaction JTA (connection factory XA) :
 * le message n'est publié qu'après le commit des données qu'il référence.
 */
@Stateless
@PermitAll
public class NotificationService {

    public static final String QUEUE_BULLETIN = "java:/jms/queue/BulletinQueue";
    public static final String TOPIC_NOTIFICATION = "java:/jms/topic/NotificationTopic";

    public static final String TYPE_RECU_PAIEMENT = "RECU_PAIEMENT";
    public static final String TYPE_COMPTE_CREE = "COMPTE_CREE";
    public static final String TYPE_MOT_DE_PASSE = "MOT_DE_PASSE";

    @Inject
    @JMSConnectionFactory("java:/JmsXA")
    private JMSContext jms;

    @Resource(lookup = QUEUE_BULLETIN)
    private Queue bulletinQueue;

    @Resource(lookup = TOPIC_NOTIFICATION)
    private Topic notificationTopic;

    /** Demande la génération (asynchrone) du PDF + envoi email d'un bulletin. */
    public void demanderGenerationBulletin(Long bulletinId) {
        jms.createProducer().send(bulletinQueue, String.valueOf(bulletinId));
    }

    /**
     * Publie une notification email.
     *
     * @param refId identifiant de l'objet référencé (ex. paiement pour le reçu PDF), peut être null
     */
    public void notifier(String type, String destinataire, String sujet, String corps, Long refId) {
        try {
            MapMessage m = jms.createMapMessage();
            m.setString("type", type);
            m.setString("to", destinataire);
            m.setString("subject", sujet);
            m.setString("body", corps);
            if (refId != null) {
                m.setLong("refId", refId);
            }
            jms.createProducer().send(notificationTopic, m);
        } catch (JMSException e) {
            throw new jakarta.ejb.EJBException("Publication JMS impossible", e);
        }
    }
}
