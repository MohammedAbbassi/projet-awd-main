package com.esprit.awd.identity.controller;

import com.esprit.awd.identity.dto.AuthResponse;
import com.esprit.awd.identity.dto.LoginRequest;
import com.esprit.awd.identity.dto.RefreshRequest;
import com.esprit.awd.identity.dto.RegisterRequest;
import com.esprit.awd.identity.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentification", description = "Endpoints d'inscription, connexion et émission de tokens JWT")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(summary = "Inscription d'un nouvel utilisateur", description = "Crée un compte (Client ou Vendeur) avec mot de passe haché et retourne un token JWT")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Utilisateur créé avec succès"),
            @ApiResponse(responseCode = "400", description = "Données invalides"),
            @ApiResponse(responseCode = "409", description = "Adresse email déjà existante")
    })
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    @Operation(
            summary = "Authentification utilisateur",
            description = "Verifie les identifiants et genere un token JWT (200 OK). "
                    + "Comptes demo pre-charges : admin@esprit.tn / admin123 (ROLE_ADMIN), "
                    + "beginner@esprit.tn / password123 (ROLE_USER), seller@esprit.tn / password123 (ROLE_SELLER). "
                    + "Le champ 'instance' et le header 'X-Service-Instance' indiquent quelle instance a traite la requete."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Authentification réussie"),
            @ApiResponse(responseCode = "401", description = "Identifiants invalides"),
            @ApiResponse(responseCode = "403", description = "Compte suspendu")
    })
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rafraichir le token JWT", description = "Echange un refreshToken valide contre une nouvelle paire accessToken/refreshToken")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Tokens regeneres"),
            @ApiResponse(responseCode = "401", description = "Refresh token invalide ou expire")
    })
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
    }
}
