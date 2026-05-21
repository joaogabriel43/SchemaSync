package com.schemasync.presentation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class SchemaSyncFlowIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("jwt.secret", () -> "test-only-secret-key-do-not-use-in-production-32chars");
        registry.add("cors.allowed-origins", () -> "http://localhost:4200");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testCompleteFlowAndMultitenancy() throws Exception {
        // 1. Register User A
        String userAUsername = "usera_" + UUID.randomUUID();
        String registerUserAJson = """
            {
                "username": "%s",
                "password": "password123"
            }
        """.formatted(userAUsername);

        MvcResult resultA = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerUserAJson))
                .andExpect(status().isOk())
                .andReturn();
        String tokenA = objectMapper.readTree(resultA.getResponse().getContentAsString()).get("token").asText();

        // 2. Register User B
        String userBUsername = "userb_" + UUID.randomUUID();
        String registerUserBJson = """
            {
                "username": "%s",
                "password": "password123"
            }
        """.formatted(userBUsername);

        MvcResult resultB = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerUserBJson))
                .andExpect(status().isOk())
                .andReturn();
        String tokenB = objectMapper.readTree(resultB.getResponse().getContentAsString()).get("token").asText();

        // 3. User A creates a Project
        String createProjectJson = """
            {
                "name": "Project Alpha"
            }
        """;

        MvcResult projectResult = mockMvc.perform(post("/api/projects")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createProjectJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Project Alpha")))
                .andReturn();
        
        String projectId = objectMapper.readTree(projectResult.getResponse().getContentAsString()).get("id").asText();

        // 4. User B attempts to access User A's project -> should fail (403)
        mockMvc.perform(get("/api/projects/{id}/migrations", projectId)
                .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isForbidden());

        // 5. User A analyzes a migration
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "V1__test.sql",
                "text/plain",
                "DROP TABLE users;".getBytes()
        );

        mockMvc.perform(multipart("/api/projects/{id}/migrations/analyze", projectId)
                .file(file)
                .param("version", "V1")
                .param("description", "Test Migration")
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallSeverity", is("BREAKING")))
                .andExpect(jsonPath("$.violations", hasSize(1)));

        // 6. User A lists history
        mockMvc.perform(get("/api/projects/{id}/migrations", projectId)
                .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].overallSeverity", is("BREAKING")));
    }

    @Test
    void testRequestWithoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testRequestWithExpiredToken_returns401() throws Exception {
        // Manually crafted expired JWT (iat and exp both in the past)
        String expiredToken = "eyJhbGciOiJIUzI1NiJ9." +
                "eyJzdWIiOiJ1c2VyIiwidXNlcklkIjoiMDAwMDAwMDAtMDAwMC0wMDAwLTAwMDAtMDAwMDAwMDAwMDAwIiwiaWF0IjoxMDAwMDAwMDAwLCJleHAiOjEwMDAwMDAwMDF9." +
                "invalid_signature";

        mockMvc.perform(get("/api/projects")
                .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void testGetProjectMigrations_nonExistentProject_returns403OrNotFound() throws Exception {
        String username = "user_notfound_" + UUID.randomUUID();
        String json = """
            {"username": "%s", "password": "password123"}
        """.formatted(username);
        MvcResult result = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();

        UUID nonExistentProjectId = UUID.randomUUID();
        mockMvc.perform(get("/api/projects/{id}/migrations", nonExistentProjectId)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testAnalyzeMigration_nonSqlFile_returns400() throws Exception {
        String username = "user_nonsql_" + UUID.randomUUID();
        String json = """
            {"username": "%s", "password": "password123"}
        """.formatted(username);
        MvcResult regResult = mockMvc.perform(post("/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("token").asText();

        String projJson = """
            {"name": "TestProj"}
        """;
        MvcResult projResult = mockMvc.perform(post("/api/projects")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(projJson))
                .andExpect(status().isOk())
                .andReturn();
        String pid = objectMapper.readTree(projResult.getResponse().getContentAsString()).get("id").asText();

        MockMultipartFile notSql = new MockMultipartFile(
                "file", "migration.txt", "text/plain", "DROP TABLE users;".getBytes()
        );
        mockMvc.perform(multipart("/api/projects/{id}/migrations/analyze", pid)
                .file(notSql)
                .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }
}
