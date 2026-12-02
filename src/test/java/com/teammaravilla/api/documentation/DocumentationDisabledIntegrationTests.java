package com.teammaravilla.api.documentation;

import com.teammaravilla.api.auth.JwtService;
import com.teammaravilla.api.auth.JwtTestSupport;
import com.teammaravilla.api.user.User;
import com.teammaravilla.api.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"springdoc.api-docs.enabled=false", "springdoc.swagger-ui.enabled=false"})
@AutoConfigureMockMvc
@Transactional
class DocumentationDisabledIntegrationTests extends JwtTestSupport {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;
    @Autowired JwtService tokens;

    @Test
    void documentationCannotBeAccessedWithoutAuthentication() throws Exception {
        for (String path : new String[]{"/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config",
                "/swagger-ui.html", "/swagger-ui/index.html"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void documentationIsDeniedEvenWithValidJwtWhileBusinessEndpointsStillWork() throws Exception {
        String name = "doc" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        var user = users.saveAndFlush(new User(name, name + "@example.com", passwords.encode("Doc-Test-Password-123")));
        String bearer = "Bearer " + tokens.create(user.getId());
        for (String path : new String[]{"/v3/api-docs", "/v3/api-docs.yaml", "/swagger-ui.html", "/swagger-ui/index.html"}) {
            mvc.perform(get(path).header("Authorization", bearer)).andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/auth/me").header("Authorization", bearer)).andExpect(status().isOk());
    }
}
