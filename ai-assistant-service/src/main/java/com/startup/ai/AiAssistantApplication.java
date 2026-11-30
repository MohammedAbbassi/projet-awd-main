package com.startup.ai;

import com.startup.ai.entity.*;
import com.startup.ai.repository.AiConversationRepository;
import com.startup.ai.repository.AiMessageRepository;
import com.startup.ai.repository.AiRecommendationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
@EnableDiscoveryClient
public class AiAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiAssistantApplication.class, args);
    }

    @Bean
    CommandLineRunner initAiData(
            AiConversationRepository convRepo,
            AiMessageRepository msgRepo,
            AiRecommendationRepository recRepo) {
        return args -> {
            if (convRepo.count() == 0) {
                // Discussion initiale avec l'IA
                AiConversation conv = convRepo.save(new AiConversation(1L, "seller@esprit.tn", "Validation positionnement boutique artisanale"));

                msgRepo.saveAll(List.of(
                        new AiMessage(conv, MessageSender.USER, "Je lance une boutique de tapis berberes faits main. Quel canal publicitaire privilegier en Tunisie et a l'export ?", PromptType.MARKETING_STRATEGY),
                        new AiMessage(conv, MessageSender.ASSISTANT, "Pour l'artisanat d'art, le visuel est votre atout numero 1. Privilegiez des videos Reels et TikTok montrant la tisseuse a l'oeuvre (storytelling authentique). En Tunisie, proposez le Cash on Delivery avec confirmation telephonique. Pour l'export vers l'Europe, mettez en avant la certification 'Fait main' et une garantie satisfait ou rembourse.", PromptType.MARKETING_STRATEGY)
                ));

                // Recommandations strategiques IA pre-calculees
                recRepo.saveAll(List.of(
                        new AiRecommendation(1L, "PRICING", "Optimiser le panier moyen avec un bundle",
                                "Proposez une offre groupee (Tapis + Coussin assorti) avec 15% de remise pour augmenter votre panier moyen de 45 TND.", 9, "/api/products"),
                        new AiRecommendation(1L, "LOGISTICS", "Activer la confirmation de commande par WhatsApp",
                                "Les marchands qui confirment manuellement ou par bot WhatsApp leurs commandes reduisent leur taux de retour de colis de 35% en Tunisie et au Maroc.", 10, "/api/orders"),
                        new AiRecommendation(1L, "BRANDING", "Harmoniser la palette de couleurs",
                                "Votre taux de conversion grimpe de 18% lorsque vos fiches produits utilisent les memes codes couleur que votre logo officiel.", 8, "/api/brands")
                ));
            }
        };
    }
}
