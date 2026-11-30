package com.esprit.awd.marketing;

import com.esprit.awd.marketing.entity.*;
import com.esprit.awd.marketing.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling
public class MarketingServiceApplication {

    private static final Logger log = LoggerFactory.getLogger(MarketingServiceApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(MarketingServiceApplication.class, args);
    }

    /**
     * Jeu de donnees de demonstration pour le vendeur de reference (seller@esprit.tn).
     * Aucun secret ni jeton n'est genere ni expose dans les logs.
     */
    @Bean
    @ConditionalOnProperty(name = "marketing.seed.enabled", havingValue = "true", matchIfMissing = true)
    public CommandLineRunner initMarketingData(MarketingCampaignRepository campaignRepo,
                                               MarketingContentRepository contentRepo,
                                               SocialAccountRepository socialAccountRepo,
                                               ScheduledPublicationRepository publicationRepo,
                                               PerformanceMetricRepository metricRepo) {
        return args -> {
            log.info("""

                    ========================================================================
                     Marketing Studio Service pret !
                     Swagger Gateway : http://localhost:8080/swagger-ui.html
                     Swagger Direct  : http://localhost:8088/swagger-ui.html
                     Authentification: Authorization: Bearer <JWT> (identity-service)
                    ========================================================================
                    """);

            if (campaignRepo.count() > 0) {
                return;
            }

            String sellerEmail = "seller@esprit.tn";

            SocialAccount instagram = new SocialAccount();
            instagram.setStoreId(1L);
            instagram.setOwnerEmail(sellerEmail);
            instagram.setPlatform(SocialPlatform.INSTAGRAM);
            instagram.setAccountName("Tijara360 Mode");
            instagram.setAccountHandle("@tijara360.mode");
            instagram.connectAccount();

            SocialAccount facebook = new SocialAccount();
            facebook.setStoreId(1L);
            facebook.setOwnerEmail(sellerEmail);
            facebook.setPlatform(SocialPlatform.FACEBOOK);
            facebook.setAccountName("Tijara360 Boutique Officielle");
            facebook.setAccountHandle("fb.com/tijara360mode");
            facebook.connectAccount();

            SocialAccount tiktok = new SocialAccount();
            tiktok.setStoreId(1L);
            tiktok.setOwnerEmail(sellerEmail);
            tiktok.setPlatform(SocialPlatform.TIKTOK);
            tiktok.setAccountName("Tijara360 Live");
            tiktok.setAccountHandle("@tijara360_live");
            tiktok.connectAccount();

            socialAccountRepo.saveAll(List.of(instagram, facebook, tiktok));

            MarketingCampaign winterCampaign = new MarketingCampaign();
            winterCampaign.createCampaign(
                    1L,
                    sellerEmail,
                    "Lancement Collection Hiver 2026",
                    "OMNICHANNEL",
                    "Augmenter les ventes en ligne de 35% sur Instagram et TikTok",
                    new BigDecimal("1500.00"),
                    LocalDate.now().minusDays(5),
                    LocalDate.now().plusDays(25),
                    CampaignStatus.ACTIVE
            );
            campaignRepo.save(winterCampaign);

            MarketingCampaign promoCampaign = new MarketingCampaign();
            promoCampaign.createCampaign(
                    1L,
                    sellerEmail,
                    "Offre Weekend Livraison Gratuite",
                    "FACEBOOK",
                    "Convertir les abonnes Facebook en commandes directes",
                    new BigDecimal("600.00"),
                    LocalDate.now().plusDays(2),
                    LocalDate.now().plusDays(9),
                    CampaignStatus.DRAFT
            );
            campaignRepo.save(promoCampaign);

            MarketingContent reelContent = new MarketingContent();
            reelContent.createContent(
                    winterCampaign,
                    "Reel Teaser Manteaux Hiver",
                    "Decouvrez notre nouvelle collection hiver fabriquee en Tunisie - livraison 48h !",
                    "https://cdn.tijara360.tn/media/hiver-teaser.mp4",
                    ContentType.REEL
            );

            MarketingContent carouselContent = new MarketingContent();
            carouselContent.createContent(
                    winterCampaign,
                    "Carrousel Top 5 Coups de Coeur",
                    "Swipez pour voir les 5 pieces les plus demandees cette semaine.",
                    "https://cdn.tijara360.tn/media/top5-carousel.jpg",
                    ContentType.CAROUSEL
            );

            MarketingContent promoPostContent = new MarketingContent();
            promoPostContent.createContent(
                    promoCampaign,
                    "Affiche Livraison Gratuite",
                    "Livraison offerte sur toute la Tunisie des 99 DT d'achat ce week-end.",
                    "https://cdn.tijara360.tn/media/livraison-gratuite.png",
                    ContentType.IMAGE
            );

            contentRepo.saveAll(List.of(reelContent, carouselContent, promoPostContent));

            ScheduledPublication igPublished = new ScheduledPublication();
            igPublished.setCampaign(winterCampaign);
            igPublished.setContent(reelContent);
            igPublished.setSocialAccount(instagram);
            igPublished.setScheduledDate(LocalDateTime.now().minusDays(2));
            igPublished.publishContent();
            igPublished.setPublishedAt(LocalDateTime.now().minusDays(2));
            igPublished.setCaption(reelContent.getDescription());

            ScheduledPublication ttPublished = new ScheduledPublication();
            ttPublished.setCampaign(winterCampaign);
            ttPublished.setContent(reelContent);
            ttPublished.setSocialAccount(tiktok);
            ttPublished.setScheduledDate(LocalDateTime.now().minusDays(1));
            ttPublished.publishContent();
            ttPublished.setPublishedAt(LocalDateTime.now().minusDays(1));
            ttPublished.setCaption("Nouvelle collection dispo sur Tijara360 !");

            ScheduledPublication fbScheduled = new ScheduledPublication();
            fbScheduled.setCampaign(winterCampaign);
            fbScheduled.setContent(carouselContent);
            fbScheduled.setSocialAccount(facebook);
            fbScheduled.schedulePublication(LocalDateTime.now().plusDays(3));
            fbScheduled.setCaption(carouselContent.getDescription());

            publicationRepo.saveAll(List.of(igPublished, ttPublished, fbScheduled));

            PerformanceMetric igMetric = new PerformanceMetric();
            igMetric.setPublication(igPublished);
            igMetric.setDataSource("SEED_DEMO");
            igMetric.updateMetric(4500, 390, 42, 28);

            PerformanceMetric ttMetric = new PerformanceMetric();
            ttMetric.setPublication(ttPublished);
            ttMetric.setDataSource("SEED_DEMO");
            ttMetric.updateMetric(8200, 910, 65, 115);

            metricRepo.saveAll(List.of(igMetric, ttMetric));
        };
    }
}
