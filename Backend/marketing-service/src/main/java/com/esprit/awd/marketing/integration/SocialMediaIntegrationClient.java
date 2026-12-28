package com.esprit.awd.marketing.integration;

import com.esprit.awd.marketing.entity.ScheduledPublication;

/**
 * Contrat d'integration externe avec les plateformes sociales (Meta Instagram/Facebook, TikTok, etc.).
 */
public interface SocialMediaIntegrationClient {

    DispatchResult publish(ScheduledPublication publication);

    record DispatchResult(boolean success, String externalPostId, String message, boolean simulated) {}
}
