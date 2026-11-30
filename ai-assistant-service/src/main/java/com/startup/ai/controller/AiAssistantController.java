package com.startup.ai.controller;

import com.startup.ai.dto.ChatRequest;
import com.startup.ai.dto.ChatResponse;
import com.startup.ai.dto.GenerateRequest;
import com.startup.ai.dto.GenerateResponse;
import com.startup.ai.entity.AiConversation;
import com.startup.ai.entity.AiMessage;
import com.startup.ai.entity.AiRecommendation;
import com.startup.ai.service.AiAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Assistant", description = "Copilote IA pour entrepreneurs et vendeurs e-commerce (Naming, Copywriting, Conseils)")
public class AiAssistantController {

    private final AiAssistantService aiService;

    public AiAssistantController(AiAssistantService aiService) {
        this.aiService = aiService;
    }

    @Operation(summary = "Discuter avec l'assistant IA", description = "Envoie un message et conserve l'historique conversationnel")
    @ApiResponse(responseCode = "200", description = "Reponse genere avec succes")
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = aiService.processChat(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Generation directe de contenu IA", description = "Genere des noms de marques, slogans, fiches produits ou plans marketing")
    @ApiResponse(responseCode = "200", description = "Contenu genere")
    @PostMapping("/generate")
    public ResponseEntity<GenerateResponse> generate(@Valid @RequestBody GenerateRequest request) {
        GenerateResponse response = aiService.generateContent(request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Lister les discussions IA de l'utilisateur")
    @ApiResponse(responseCode = "200", description = "Discussions listees")
    @GetMapping("/conversations")
    public List<AiConversation> getConversations(@RequestParam(required = false) String userEmail) {
        if (userEmail != null && !userEmail.isBlank()) {
            return aiService.getUserConversations(userEmail);
        }
        return aiService.getUserConversations("seller@esprit.tn");
    }

    @Operation(summary = "Consulter une discussion et ses messages")
    @ApiResponse(responseCode = "200", description = "Conversation trouvee")
    @ApiResponse(responseCode = "404", description = "Conversation introuvable")
    @GetMapping("/conversations/{id}")
    public ResponseEntity<AiConversation> getConversationById(@PathVariable Long id) {
        return aiService.getConversationById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Recuperer les messages d'une discussion")
    @ApiResponse(responseCode = "200", description = "Messages recuperes")
    @GetMapping("/conversations/{id}/messages")
    public List<AiMessage> getMessages(@PathVariable Long id) {
        return aiService.getMessages(id);
    }

    @Operation(summary = "Supprimer une discussion IA")
    @ApiResponse(responseCode = "204", description = "Conversation supprimee")
    @ApiResponse(responseCode = "404", description = "Conversation introuvable")
    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long id) {
        if (aiService.deleteConversation(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @Operation(summary = "Recommandations IA proactives pour un projet / boutique")
    @ApiResponse(responseCode = "200", description = "Recommandations strategiques retournees")
    @GetMapping("/recommendations")
    public List<AiRecommendation> getRecommendations(@RequestParam(required = false) Long projectId) {
        return aiService.getRecommendations(projectId);
    }

    @Operation(summary = "Marquer une recommandation IA comme appliquee")
    @ApiResponse(responseCode = "200", description = "Recommandation validee")
    @ApiResponse(responseCode = "404", description = "Recommandation introuvable")
    @PostMapping("/recommendations/{id}/apply")
    public ResponseEntity<Void> applyRecommendation(@PathVariable Long id) {
        if (aiService.applyRecommendation(id)) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
}
