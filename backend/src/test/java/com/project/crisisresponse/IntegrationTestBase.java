package com.project.crisisresponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.crisisresponse.auth.jwt.JwtService;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.user.Role;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;

/**
 * Base class for tests that need the whole application and a real PostgreSQL (with pgvector).
 * One container is shared by all subclasses and stopped when the test JVM exits.
 * Every test creates its own users/data with unique values, so tests do not interfere.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestBase {

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"));

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void applicationProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.jwt.secret", () -> "integration-test-secret-key-with-more-than-32-characters");
        registry.add("app.jwt.expiration-minutes", () -> "60");
        // Tests create their own data; the demo seeder must not add extra resources to the shared database.
        registry.add("app.seed.demo-data", () -> "false");
    }

    protected static final String PASSWORD = "Passw0rdOK";

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected UserRepository userRepository;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected JwtService jwtService;

    protected String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@test.local";
    }

    protected User createUser(Role... roles) {
        User user = new User(uniqueEmail(), passwordEncoder.encode(PASSWORD),
                "Test User", new HashSet<>(Arrays.asList(roles)), true);
        return userRepository.save(user);
    }

    /** Creates a user with the given roles and returns the value for the Authorization header. */
    protected String bearerFor(Role... roles) {
        User user = createUser(roles);
        return "Bearer " + jwtService.generateToken(AppUserPrincipal.from(user));
    }

    protected String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    protected JsonNode body(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
