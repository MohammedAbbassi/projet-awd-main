package com.esprit.awd.identity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @Schema(description = "Adresse email unique", example = "newuser@esprit.tn")
    @NotBlank(message = "L'adresse email est obligatoire")
    @Email(message = "Format d'email invalide")
    private String email;

    @Schema(description = "Mot de passe (min 6 caracteres)", example = "password123")
    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 6, message = "Le mot de passe doit comporter au moins 6 caractères")
    private String password;

    @Schema(description = "Role souhaite (ROLE_USER, ROLE_SELLER, ROLE_ADMIN)", example = "ROLE_USER")
    private String role; // "ROLE_USER" ou "ROLE_SELLER"

    @Schema(description = "Prenom", example = "Mohamed")
    private String firstName;

    @Schema(description = "Nom", example = "Abbassi")
    private String lastName;

    @Schema(description = "Telephone", example = "+216 22 333 444")
    private String phone;

    public RegisterRequest() {}

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
