package com.startup.ai.service;

import com.startup.ai.dto.ChatRequest;
import com.startup.ai.dto.ChatResponse;
import com.startup.ai.dto.GenerateRequest;
import com.startup.ai.dto.GenerateResponse;
import com.startup.ai.entity.*;
import com.startup.ai.repository.AiConversationRepository;
import com.startup.ai.repository.AiMessageRepository;
import com.startup.ai.repository.AiRecommendationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class AiAssistantService {

    private final AiConversationRepository conversationRepository;
    private final AiMessageRepository messageRepository;
    private final AiRecommendationRepository recommendationRepository;

    public AiAssistantService(
            AiConversationRepository conversationRepository,
            AiMessageRepository messageRepository,
            AiRecommendationRepository recommendationRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.recommendationRepository = recommendationRepository;
    }

    public ChatResponse processChat(ChatRequest request) {
        AiConversation conversation;
        if (request.conversationId() != null && conversationRepository.existsById(request.conversationId())) {
            conversation = conversationRepository.findById(request.conversationId()).orElseThrow();
        } else {
            String title = request.message().length() > 40
                    ? request.message().substring(0, 37) + "..."
                    : request.message();
            conversation = conversationRepository.save(new AiConversation(request.projectId(), request.userEmail(), title));
        }

        PromptType type = request.promptType() != null ? request.promptType() : PromptType.GENERAL_CHAT;

        // Sauvegarder le message utilisateur
        messageRepository.save(new AiMessage(conversation, MessageSender.USER, request.message(), type));

        // Generer la reponse de l'assistant IA
        String replyText = generateReplyText(request.message(), type);
        List<String> followUps = generateFollowUps(type);

        // Sauvegarder le message assistant
        messageRepository.save(new AiMessage(conversation, MessageSender.ASSISTANT, replyText, type));

        return new ChatResponse(conversation.getId(), replyText, type, followUps);
    }

    public GenerateResponse generateContent(GenerateRequest req) {
        String topic = req.topic();
        String country = req.targetCountry() != null ? req.targetCountry() : "Maghreb (Tunisie, Maroc, Algérie)";
        List<String> items = new ArrayList<>();
        StringBuilder formatted = new StringBuilder();

        switch (req.taskType()) {
            case GENERATE_BRAND_NAMES -> {
                items.add("Zaytouna Modern (" + country + " - Authenticite & Racine)");
                items.add("MedinaCraft Hub (E-commerce artisanal & digital)");
                items.add("Numidia Express (Logistique & Commerce agile)");
                items.add("Atlas Pure (Minimaliste & Premium)");
                items.add("Carthage Studio (Raffinement & Design)");
                formatted.append("Voici 5 propositions de marques percutantes pour ").append(topic)
                        .append(" ciblees sur le marche ").append(country).append(":\n\n")
                        .append("1. **Zaytouna Modern** : Ancrage culturel fort, confiance immediate.\n")
                        .append("2. **MedinaCraft Hub** : Idéal pour valoriser les créations artisanales en ligne.\n")
                        .append("3. **Numidia Express** : Parfait pour le retail rapide et la livraison locale.\n")
                        .append("4. **Atlas Pure** : Positionnement haut de gamme, orienté export et diaspora.\n")
                        .append("5. **Carthage Studio** : Identité intemporelle et créative.");
            }
            case GENERATE_SLOGANS -> {
                items.add("L'excellence locale, livree chez vous.");
                items.add("Innovez, entreprenez, reussissez.");
                items.add("Votre savoir-faire merite le meilleur e-shop.");
                items.add("De notre terroir a votre quotidien.");
                formatted.append("Slogans percutants pour ").append(topic).append(":\n\n")
                        .append("• *L'excellence locale, livree chez vous.* (Axe confiance & proximite)\n")
                        .append("• *Votre savoir-faire merite le meilleur e-shop.* (Axe valorisation marchand)\n")
                        .append("• *De notre terroir a votre quotidien.* (Axe emotion & authenticite)");
            }
            case PRODUCT_COPYWRITING -> {
                items.add("Description courte pour Instagram / TikTok Shop");
                items.add("Fiche technique complete avec arguments de conversion");
                items.add("Bandeau de reasurance paiement a la livraison (COD)");
                formatted.append("### Fiche Produit Optimisee Conversion : ").append(topic).append("\n\n")
                        .append("**Accroche :** Decouvrez l'alliance parfaite entre tradition et elegance moderne.\n\n")
                        .append("**Points forts :**\n")
                        .append("- Conception soignee avec materiaux premium selectionnes\n")
                        .append("- Finition artisanale garantissant authenticite et longevite\n")
                        .append("- Garantie satisfaction et echange sous 14 jours\n\n")
                        .append("**Livraison & Paiement :** Expedition rapide sous 24-48h sur toute la ")
                        .append(country).append(". Paiement a la livraison en especes ou en ligne securise.");
            }
            case MARKETING_STRATEGY -> {
                items.add("Strategie TikTok/Reels de coulisses de fabrication (Behind the scenes)");
                items.add("Campagne d'influenceurs micro-createurs a Tunis, Casablanca et Alger");
                items.add("Offre de bienvenue -10% avec collecte d'e-mails pour retargeting");
                formatted.append("### Strategie Marketing E-commerce pour : ").append(topic).append("\n\n")
                        .append("1. **Phase de Teasing (J-7) :** Reels montrant la fabrication et sondage Instagram.\n")
                        .append("2. **Jour de Lancement (J-0) :** Code promo exclusif `BIENVENUE10` limite aux 50 premieres commandes.\n")
                        .append("3. **Reassurance :** Afficher les avis clients WhatsApp et la preuve de livraison en direct.");
            }
            default -> {
                items.add("Conseil strategique 1");
                items.add("Conseil strategique 2");
                formatted.append("Analyse realisee avec succes pour ").append(topic);
            }
        }

        return new GenerateResponse(req.taskType(), topic, items, formatted.toString());
    }

    public List<AiConversation> getUserConversations(String email) {
        return conversationRepository.findByUserEmailOrderByUpdatedAtDesc(email);
    }

    public Optional<AiConversation> getConversationById(Long id) {
        return conversationRepository.findById(id);
    }

    public List<AiMessage> getMessages(Long conversationId) {
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    public boolean deleteConversation(Long id) {
        if (conversationRepository.existsById(id)) {
            conversationRepository.deleteById(id);
            return true;
        }
        return false;
    }

    public List<AiRecommendation> getRecommendations(Long projectId) {
        if (projectId != null) {
            return recommendationRepository.findByProjectIdOrderByImpactScoreDesc(projectId);
        }
        return recommendationRepository.findByAppliedFalseOrderByImpactScoreDesc();
    }

    public boolean applyRecommendation(Long id) {
        return recommendationRepository.findById(id).map(r -> {
            r.setApplied(true);
            recommendationRepository.save(r);
            return true;
        }).orElse(false);
    }

    private String generateReplyText(String message, PromptType type) {
        String lower = message.toLowerCase();
        if (lower.contains("bonjour") || lower.contains("salut") || lower.contains("aslema")) {
            return "Aslema ! Je suis votre copilote IA pour votre projet e-commerce et entrepreneurial. " +
                    "Comment puis-je vous aider aujourd'hui ? (Validation d'idée, naming, stratégie de prix, ou fiches produits ?)";
        }
        if (lower.contains("prix") || lower.contains("tarif") || lower.contains("marge")) {
            return "Pour fixer votre prix de vente au Maghreb, tenez compte de la règle des 3 tiers : " +
                    "1/3 Coût matière/approvisionnement, 1/3 Logistique & marketing (livraison COD + acquisition pub), et 1/3 Marge nette. " +
                    "Sur les paniers de 50 à 150 TND / 200 à 600 MAD, le seuil de sensibilité au prix est souvent compensé par la livraison gratuite au-delà d'un montant cible.";
        }
        if (lower.contains("livraison") || lower.contains("cod") || lower.contains("paiement")) {
            return "Sur le marché nord-africain, le paiement à la livraison (Cash on Delivery) représente plus de 75% des transactions. " +
                    "Pour minimiser les retours non livrés : confirmez impérativement chaque commande par appel téléphonique ou message WhatsApp automatique avant l'expédition !";
        }
        return "Analyse IA : Pour accélérer votre lancement, concentrez-vous sur une offre d'entrée de gamme claire " +
                "avec 3 à 5 produits phares. Mettez en avant la qualité locale et assurez une expérience mobile sans friction avec un checkout en 2 étapes maximum.";
    }

    private List<String> generateFollowUps(PromptType type) {
        return List.of(
                "Générer une proposition de nom de marque",
                "Rédiger un argumentaire de vente pour les réseaux sociaux",
                "Optimiser ma structure de coûts et de marge"
        );
    }
}
