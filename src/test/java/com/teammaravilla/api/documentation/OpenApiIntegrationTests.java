package com.teammaravilla.api.documentation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.teammaravilla.api.auth.JwtTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.Set;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
@AutoConfigureMockMvc
@Transactional
class OpenApiIntegrationTests extends JwtTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private JsonNode document() throws Exception {
        return json.readTree(mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    void documentContainsExactlyTheSixteenOperations() throws Exception {
        var paths = document().path("paths");
        Map<String, Set<String>> expected = Map.ofEntries(
                Map.entry("/api/auth/register", Set.of("post")),
                Map.entry("/api/auth/login", Set.of("post")),
                Map.entry("/api/auth/me", Set.of("get")),
                Map.entry("/api/products", Set.of("get")),
                Map.entry("/api/recipes", Set.of("get")),
                Map.entry("/api/recipes/{id}", Set.of("get")),
                Map.entry("/api/lists", Set.of("get", "post")),
                Map.entry("/api/lists/{id}", Set.of("get", "put", "delete")),
                Map.entry("/api/lists/{listId}/items/{productId}", Set.of("put", "delete")),
                Map.entry("/api/favorites", Set.of("get")),
                Map.entry("/api/favorites/{recipeId}", Set.of("put", "delete")));
        assertThat(paths.size()).isEqualTo(expected.size());
        expected.forEach((path, methods) -> {
            var actual = new java.util.HashSet<String>();
            paths.path(path).fieldNames().forEachRemaining(actual::add);
            assertThat(actual).as(path).isEqualTo(methods);
        });
    }

    @Test
    void bearerSecurityIsDocumentedWithoutClientSuppliedIdentity() throws Exception {
        var doc = document();
        var scheme = doc.at("/components/securitySchemes/bearerAuth");
        assertThat(scheme.path("type").asText()).isEqualTo("http");
        assertThat(scheme.path("scheme").asText()).isEqualTo("bearer");
        assertThat(scheme.path("bearerFormat").asText()).isEqualTo("JWT");
        doc.path("paths").properties().forEach(path -> path.getValue().forEach(operation -> {
            boolean publicEndpoint = path.getKey().equals("/api/auth/login")
                    || path.getKey().equals("/api/auth/register");
            if (publicEndpoint) assertThat(operation.path("security").isEmpty()).isTrue();
            else assertThat(operation.path("security").toString()).contains("bearerAuth");
            operation.path("parameters").forEach(parameter ->
                    assertThat(parameter.path("name").asText()).isNotEqualTo("userId"));
        }));
    }

    @Test
    void requestValidationAndSafeResponseSchemasArePresent() throws Exception {
        var schemas = document().at("/components/schemas");
        var registration = schemas.path("RegisterRequest").path("properties");
        assertThat(registration.path("username").path("minLength").asInt()).isEqualTo(3);
        assertThat(registration.path("password").path("minLength").asInt()).isEqualTo(12);
        assertThat(registration.path("password").path("writeOnly").asBoolean()).isTrue();
        assertThat(registration.path("password").path("description").asText()).contains("72 bytes");
        for (String schema : new String[]{"UserResponse", "RegisterResponse", "LoginResponse"}) {
            assertThat(schemas.path(schema).isMissingNode()).isFalse();
            assertThat(schemas.path(schema).toString()).doesNotContain("passwordHash", "\"password\"");
        }
        assertThat(schemas.path("PutListItemRequest").path("properties").path("quantity")
                .path("minimum").asInt()).isEqualTo(1);
    }

    @Test
    void documentsActualCreationAndEmptyResponseStatuses() throws Exception {
        var paths = document().path("paths");
        assertThat(paths.path("/api/lists").path("post").path("responses").has("201")).isTrue();
        assertThat(paths.path("/api/lists").path("post").path("responses").has("409")).isTrue();
        var deleted = paths.path("/api/favorites/{recipeId}").path("delete").path("responses");
        assertThat(deleted.has("204")).isTrue();
        assertThat(deleted.has("404")).isTrue();
        assertThat(deleted.path("204").path("content").isEmpty()).isTrue();
        assertThat(deleted.path("401").path("content").has("application/problem+json")).isTrue();
    }

    @Test
    void swaggerResourcesAndConfigurationAreAccessibleWhenEnabled() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.persistAuthorization").value(false));
    }

    @Test
    void enablingDocumentationDoesNotExposePrivateEndpoints() throws Exception {
        for (String path : new String[]{"/api/auth/me", "/api/products", "/api/recipes", "/api/lists", "/api/favorites"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", "Bearer invalid"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/register").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
    }
}
