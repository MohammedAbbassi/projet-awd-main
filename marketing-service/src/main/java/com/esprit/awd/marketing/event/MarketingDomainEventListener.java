package com.esprit.awd.marketing.event;

import com.esprit.awd.marketing.config.RabbitMQConfig;
import com.esprit.awd.marketing.entity.CampaignStatus;
import com.esprit.awd.marketing.entity.MarketingCampaign;
import com.esprit.awd.marketing.repository.MarketingCampaignRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Consommateur d'evenements RabbitMQ provenant des autres microservices (Store Service, Identity Service).
 * En cas d'erreur de format/traitement, Spring AMQP applique Retry puis redirige vers la DLQ (marketing.inbound.dlq).
 */
@Component
public class MarketingDomainEventListener {

    private static final Logger log = LoggerFactory.getLogger(MarketingDomainEventListener.class);

    private final MarketingCampaignRepository campaignRepository;

    public MarketingDomainEventListener(MarketingCampaignRepository campaignRepository) {
        this.campaignRepository = campaignRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.MARKETING_INBOUND_QUEUE)
    @Transactional
    public void onDomainEvent(DomainEventEnvelope envelope) {
        if (envelope == null || envelope.getType() == null || envelope.getPayload() == null) {
            throw new IllegalArgumentException("Enveloppe d'evenement invalide ou incomplete");
        }
        String eventType = envelope.getType().trim();
        Map<String, Object> payload = envelope.getPayload();

        switch (eventType) {
            case "StoreDeleted" -> handleStoreDeleted(payload, envelope.getEventId());
            case "UserRegistered" -> handleUserRegistered(payload, envelope.getEventId());
            default -> log.info("Evenement entrant ignore sans erreur [type={}, eventId={}]",
                    eventType, envelope.getEventId());
        }
    }

    private void handleStoreDeleted(Map<String, Object> payload, String eventId) {
        Object rawStoreId = payload.get("storeId");
        if (!(rawStoreId instanceof Number storeNum)) {
            throw new IllegalArgumentException("StoreDeleted exige un champ numerique storeId (eventId=" + eventId + ")");
        }
        Long storeId = storeNum.longValue();
        List<MarketingCampaign> impacted = campaignRepository.findByStoreIdAndStatusIn(
                storeId, List.of(CampaignStatus.DRAFT, CampaignStatus.ACTIVE));

        for (MarketingCampaign campaign : impacted) {
            campaign.setStatus(CampaignStatus.PAUSED);
        }
        if (!impacted.isEmpty()) {
            campaignRepository.saveAll(impacted);
        }
        log.info("Evenement StoreDeleted traite [storeId={}, campagnesMisesEnPause={}, eventId={}]",
                storeId, impacted.size(), eventId);
    }

    private void handleUserRegistered(Map<String, Object> payload, String eventId) {
        Object email = payload.get("email");
        Object userId = payload.get("userId");
        log.info("Evenement UserRegistered recu [userId={}, email={}, eventId={}] - pret pour initialisation marketing",
                userId, email, eventId);
    }
}
