package com.rentvideo.controller;

import com.rentvideo.entity.Role;
import com.rentvideo.entity.User;
import com.rentvideo.entity.Video;
import com.rentvideo.repository.UserRepository;
import com.rentvideo.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository userRepository;
    @Autowired VideoRepository videoRepository;
    @Autowired PasswordEncoder encoder;

    private Long videoId;

    @BeforeEach
    void setUp() {
        videoRepository.deleteAll();
        userRepository.deleteAll();
        saveUser("admin@test.com", Role.ADMIN);
        saveUser("customer@test.com", Role.CUSTOMER);

        Video v1 = new Video();
        v1.setTitle("Inception"); v1.setDirector("Nolan"); v1.setGenre("Sci-Fi"); v1.setAvailable(true);
        videoId = videoRepository.save(v1).getId();

        Video v2 = new Video();
        v2.setTitle("Hidden"); v2.setDirector("X"); v2.setGenre("Drama"); v2.setAvailable(false);
        videoRepository.save(v2);
    }

    private void saveUser(String email, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode("password123"));
        u.setFirstName("First");
        u.setLastName("Last");
        u.setRole(role);
        userRepository.save(u);
    }

    // ---------- registration / login ----------

    @Test
    void register_defaultsToCustomer_andHashesPassword() throws Exception {
        String body = """
                {"email":"new@test.com","password":"secret123","firstName":"A","lastName":"B"}""";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        String stored = userRepository.findByEmailIgnoreCase("new@test.com").orElseThrow().getPassword();
        org.junit.jupiter.api.Assertions.assertTrue(stored.startsWith("$2"));
        org.junit.jupiter.api.Assertions.assertNotEquals("secret123", stored);
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        String body = """
                {"email":"admin@test.com","password":"secret123","firstName":"A","lastName":"B"}""";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void register_invalidPayload_returns400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\",\"password\":\"1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_withValidCredentials_returnsProfile() throws Exception {
        mvc.perform(get("/api/auth/login").with(httpBasic("admin@test.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        mvc.perform(get("/api/auth/login").with(httpBasic("admin@test.com", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    // ---------- authentication on videos ----------

    @Test
    void listVideos_withoutAuth_returns401() throws Exception {
        mvc.perform(get("/api/videos")).andExpect(status().isUnauthorized());
    }

    @Test
    void listVideos_asCustomer_returnsOnlyAvailable() throws Exception {
        mvc.perform(get("/api/videos").with(httpBasic("customer@test.com", "password123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Inception"));
    }

    @Test
    void getVideo_notFound_returns404() throws Exception {
        mvc.perform(get("/api/videos/99999").with(httpBasic("customer@test.com", "password123")))
                .andExpect(status().isNotFound());
    }

    // ---------- authorization on videos ----------

    private static final String VIDEO_JSON =
            "{\"title\":\"Matrix\",\"director\":\"Wachowski\",\"genre\":\"Sci-Fi\"}";

    @Test
    void createVideo_asCustomer_returns403() throws Exception {
        mvc.perform(post("/api/videos").with(httpBasic("customer@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content(VIDEO_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void createVideo_asAdmin_returns201_andDefaultsAvailable() throws Exception {
        mvc.perform(post("/api/videos").with(httpBasic("admin@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content(VIDEO_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.id", not(is(0))));
    }

    @Test
    void createVideo_invalid_returns400() throws Exception {
        mvc.perform(post("/api/videos").with(httpBasic("admin@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateVideo_asAdmin_returns200() throws Exception {
        mvc.perform(put("/api/videos/" + videoId).with(httpBasic("admin@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Inception 2\",\"director\":\"Nolan\",\"genre\":\"Sci-Fi\",\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Inception 2"))
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void updateVideo_asCustomer_returns403() throws Exception {
        mvc.perform(put("/api/videos/" + videoId).with(httpBasic("customer@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content(VIDEO_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateVideo_notFound_returns404() throws Exception {
        mvc.perform(put("/api/videos/99999").with(httpBasic("admin@test.com", "password123"))
                        .contentType(MediaType.APPLICATION_JSON).content(VIDEO_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteVideo_asAdmin_returns204_thenCustomerGets404() throws Exception {
        mvc.perform(delete("/api/videos/" + videoId).with(httpBasic("admin@test.com", "password123")))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/videos/" + videoId).with(httpBasic("customer@test.com", "password123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteVideo_asCustomer_returns403() throws Exception {
        mvc.perform(delete("/api/videos/" + videoId).with(httpBasic("customer@test.com", "password123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteVideo_notFound_returns404() throws Exception {
        mvc.perform(delete("/api/videos/99999").with(httpBasic("admin@test.com", "password123")))
                .andExpect(status().isNotFound());
    }
}
