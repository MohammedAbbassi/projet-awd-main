package com.esprit.awd.identity.service;

import com.esprit.awd.identity.dto.AuthResponse;
import com.esprit.awd.identity.dto.LoginRequest;
import com.esprit.awd.identity.dto.RegisterRequest;
import com.esprit.awd.identity.model.Role;
import com.esprit.awd.identity.model.RoleName;
import com.esprit.awd.identity.model.User;
import com.esprit.awd.identity.model.UserProfile;
import com.esprit.awd.identity.repository.RoleRepository;
import com.esprit.awd.identity.repository.UserRepository;
import com.esprit.awd.identity.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final String instanceId;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${spring.application.name:identity-service}") String appName,
                       @Value("${server.port:8082}") String serverPort) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.instanceId = appName + ":" + serverPort;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet email est deja utilise");
        }

        RoleName targetRole = RoleName.ROLE_USER;
        if (request.getRole() != null) {
            try {
                targetRole = RoleName.valueOf(request.getRole().toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }

        final RoleName resolvedRole = targetRole;
        Role role = roleRepository.findByName(resolvedRole)
                .orElseGet(() -> roleRepository.save(new Role(resolvedRole, resolvedRole.name())));

        User user = new User(request.getEmail(), passwordEncoder.encode(request.getPassword()), Set.of(role));
        user.setProfile(new UserProfile(request.getFirstName(), request.getLastName(), request.getPhone(), ""));

        userRepository.save(user);

        List<String> roleNames = List.of(resolvedRole.name());
        String token = jwtService.generateToken(user.getEmail(), roleNames);

        return new AuthResponse(
                token,
                jwtService.getExpirationMs(),
                user.getEmail(),
                roleNames,
                instanceId,
                "Compte cree via " + instanceId + ". Copiez accessToken dans Swagger -> Authorize (Bearer)."
        );
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }

        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte suspendu");
        }

        List<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .collect(Collectors.toList());

        String token = jwtService.generateToken(user.getEmail(), roleNames);

        return new AuthResponse(
                token,
                jwtService.getExpirationMs(),
                user.getEmail(),
                roleNames,
                instanceId,
                "Login 200 OK via " + instanceId + ". Copiez accessToken dans Swagger -> Authorize (Bearer) pour tester /api/v1/users/me ou /api/v1/users."
        );
    }
}
