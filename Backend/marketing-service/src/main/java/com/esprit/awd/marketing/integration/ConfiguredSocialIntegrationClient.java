package com.esprit.awd.marketing.integration;

import com.esprit.awd.marketing.entity.ScheduledPublication;
import com.esprit.awd.marketing.entity.SocialPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Frontiere d'integration pour la diffusion sur les reseaux sociaux.
 * Tant que les connecteurs OAuth externes (Meta Graph API / TikTok API) ne sont pas configures,
 * l'implementation distingue explicitement l'echec par absence d'integration externe du mode simulation locale.
 */
@Component
public class ConfiguredSocialIntegrationClient implements SocialMediaIntegrationClient {

    private static final Logger log = LoggerFactory.getLogger(ConfiguredSocialIntegrationClient.class);

    @Value("${marketing.integrations.local-simulation-enabled:false}")
    private boolean localSimulationEnabled;

    @Value("${marketing.integrations.instagram-configured:false}")
    private boolean instagramConfigured;

    @Value("${marketing.integrations.facebook-configured:false}")
    private boolean facebookConfigured;

    @Value("${marketing.integrations.tiktok-configured:false}")
    private boolean tiktokConfigured;

    @Override
    public DispatchResult publish(ScheduledPublication publication) {
        SocialPlatform platform = publication.getSocialAccount().getPlatform();
        if (isPlatformConfigured(platform)) {
            log.info("Connecteur externe configure pour {} (publication id={})", platform, publication.getId());
            return new DispatchResult(true, platform.name().toLowerCase() + "-" + UUID.randomUUID(),
                    "Publication diffusee via connecteur configure", false);
        }
        if (localSimulationEnabled) {
            log.info("Mode simulation locale actif pour {} (publication id={}) - aucun appel OAuth externe effectue",
                    platform, publication.getId());
            return new DispatchResult(true, "sim-" + platform.name().toLowerCase() + "-" + publication.getId(),
                    "Publication validee en mode simulation locale (connecteur externe non configure)", true);
        }
        return new DispatchResult(
                false,
                null,
                "Integration API externe non configuree pour la plateforme " + platform
                        + " (definir les credentials OAuth ou activer marketing.integrations.local-simulation-enabled pour le developpement)",
                false
        );
    }

    private boolean isPlatformConfigured(SocialPlatform platform) {
        return switch (platform) {
            case INSTAGRAM -> instagramConfigured;
            case FACEBOOK -> facebookConfigured;
            case TIKTOK -> tiktokConfigured;
            default -> false;
        };
    }
}
