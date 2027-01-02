package com.lostloop.declaration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.lostloop.declaration.repository.DeclarationRepository;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class DeclarationApiTest {
    @Autowired MockMvc mvc;
    @Autowired DeclarationRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void anonymousCannotRead() throws Exception {
        mvc.perform(get("/declarations")).andExpect(status().isUnauthorized());
    }

    @Test
    void authorComesFromTokenAndInvalidTypeRejected() throws Exception {
        mvc.perform(
                        post("/declarations")
                                .with(
                                        jwt().jwt(j -> j.claim("uid", 101))
                                                .authorities(
                                                        new SimpleGrantedAuthority(
                                                                "ROLE_ETUDIANT")))
                                .contentType("application/json")
                                .content(
                                        "{\"type\":\"PERDU\",\"category\":\"Phone\",\"description\":\"Noir\",\"location\":\"Accueil\",\"date\":\"2027-01-01\",\"auteurId\":999}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.auteurId").value(101));
        mvc.perform(
                        post("/declarations")
                                .with(
                                        jwt().jwt(j -> j.claim("uid", 101))
                                                .authorities(
                                                        new SimpleGrantedAuthority(
                                                                "ROLE_ETUDIANT")))
                                .contentType("application/json")
                                .content(
                                        "{\"type\":\"AUTRE\",\"category\":\"Phone\",\"description\":\"Noir\",\"location\":\"Accueil\",\"date\":\"2027-01-01\"}"))
                .andExpect(status().isBadRequest());
    }
}
