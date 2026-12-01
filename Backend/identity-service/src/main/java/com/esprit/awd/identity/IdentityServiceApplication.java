package com.esprit.awd.identity;

import com.esprit.awd.identity.model.Role;
import com.esprit.awd.identity.model.RoleName;
import com.esprit.awd.identity.model.User;
import com.esprit.awd.identity.model.UserProfile;
import com.esprit.awd.identity.repository.RoleRepository;
import com.esprit.awd.identity.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@SpringBootApplication
@EnableDiscoveryClient
public class IdentityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdentityServiceApplication.class, args);
    }

    /**
     * Initialisation des rôles et comptes de démonstration au démarrage
     */
    @Bean
    public CommandLineRunner initData(RoleRepository roleRepo, UserRepository userRepo, PasswordEncoder encoder) {
        return args -> {
            Role roleUser = roleRepo.findByName(RoleName.ROLE_USER)
                    .orElseGet(() -> roleRepo.save(new Role(RoleName.ROLE_USER, "Client / Porteur de projet débutant")));
            Role roleSeller = roleRepo.findByName(RoleName.ROLE_SELLER)
                    .orElseGet(() -> roleRepo.save(new Role(RoleName.ROLE_SELLER, "Vendeur / Marchand")));
            Role roleAdmin = roleRepo.findByName(RoleName.ROLE_ADMIN)
                    .orElseGet(() -> roleRepo.save(new Role(RoleName.ROLE_ADMIN, "Administrateur de la plateforme")));

            if (userRepo.count() == 0) {
                // Compte Débutant
                User beginner = new User("beginner@esprit.tn", encoder.encode("password123"), Set.of(roleUser));
                beginner.setProfile(new UserProfile("Sami", "Ben Ali", "+216 20 000 001", "Porteur de projet"));
                userRepo.save(beginner);

                // Compte Vendeur
                User seller = new User("seller@esprit.tn", encoder.encode("password123"), Set.of(roleSeller));
                seller.setProfile(new UserProfile("Amira", "Trabelsi", "+216 50 111 222", "Boutique Mode & Accessoires"));
                userRepo.save(seller);

                // Compte Administrateur
                User admin = new User("admin@esprit.tn", encoder.encode("admin123"), Set.of(roleAdmin));
                admin.setProfile(new UserProfile("Admin", "Plateforme", "+216 71 000 999", "Superviseur AWD"));
                userRepo.save(admin);
            }
        };
    }
}
