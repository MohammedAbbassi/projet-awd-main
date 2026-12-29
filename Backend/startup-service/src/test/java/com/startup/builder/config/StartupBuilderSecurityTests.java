package com.startup.builder.config;

import com.startup.builder.controller.StartupBuilderController;
import com.startup.builder.dto.ProjectResponse;
import com.startup.builder.service.StartupBuilderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StartupBuilderController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.security.enabled=true")
class StartupBuilderSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StartupBuilderService service;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void projectsWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void projectsWithWrongRoleReturns403() throws Exception {
        mockMvc.perform(get("/api/projects")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GUEST"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void projectsWithUserSellerOrAdminReturns200() throws Exception {
        when(service.allProjects()).thenReturn(List.of(
                new ProjectResponse(1L, 1, "Demo", "Desc", "Tech", "PLANNING", LocalDateTime.now())));

        for (String role : List.of("ROLE_USER", "ROLE_SELLER", "ROLE_ADMIN")) {
            mockMvc.perform(get("/api/projects")
                            .with(jwt().authorities(new SimpleGrantedAuthority(role))))
                    .andExpect(status().isOk());
        }
    }
}
