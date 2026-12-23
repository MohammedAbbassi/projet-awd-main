package com.esprit.awd.marketing.integration;

import com.esprit.awd.marketing.entity.ScheduledPublication;
import com.esprit.awd.marketing.entity.SocialPlatform;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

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
    @CircuitBreaker(name = "socialIntegration", fallbackMethod = "publishFallback")
    public DispatchResult publish(ScheduledPublication publication) {
        SocialPlatform platform = publication.getSocialAccount().getPlatform();
        if (isPlatformConfigured(platform)) {
            log.warn("Drapeau *-configured actif pour {} mais aucun connecteur API externe reel n'est implemente (publication id={})",
                    platform, publication.getId());
            return new DispatchResult(
                    false,
                    null,
                    "Connecteur API OAuth externe non implemente pour la plateforme " + platform
                            + " : aucune publication externe reelle effectuee",
                    false
            );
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

    @SuppressWarnings("unused")
    private DispatchResult publishFallback(ScheduledPublication publication, Throwable ex) {
        log.warn("CircuitBreaker socialIntegration actif pour la publication id={} : {}",
                publication.getId(), ex.getMessage());
        return new DispatchResult(
                false,
                null,
                "Connecteur social temporairement protege par CircuitBreaker : " + ex.getMessage(),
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
