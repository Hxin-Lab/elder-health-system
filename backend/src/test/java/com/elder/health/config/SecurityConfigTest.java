package com.elder.health.config;

import com.elder.health.common.utils.JwtUtil;
import com.elder.health.security.JwtAuthenticationFilter;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SecurityConfigTest {
    AnnotationConfigWebApplicationContext context;
    MockMvc mvc;
    @BeforeEach void setup() {
        context = new AnnotationConfigWebApplicationContext(); context.setServletContext(new MockServletContext());
        context.register(SecurityConfig.class, WebMvcConfig.class, TestConfig.class); context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
    }
    @AfterEach void close() { if (context != null) context.close(); }
    @Test void anonymousUserCannotQueryPrivateCommonEndpoints() throws Exception {
        mvc.perform(get("/api/common/chat/history")).andExpect(status().isForbidden());
    }
    @Test void registrationAndRegionSelectionRemainPublic() throws Exception {
        mvc.perform(post("/api/common/auth/register")).andExpect(status().isOk());
        mvc.perform(get("/api/common/region/list")).andExpect(status().isOk());
    }
    @Test void corsAllowsConfiguredOriginAndPatchButRejectsOtherOrigins() throws Exception {
        mvc.perform(options("/api/common/region/list")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "PATCH")
                .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        mvc.perform(options("/api/common/region/list")
                .header("Origin", "https://untrusted.example")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
    @Test void anonymousUserCannotWriteRegions() throws Exception {
        mvc.perform(post("/api/common/region/community")).andExpect(status().isForbidden());
        mvc.perform(delete("/api/common/region/community/1")).andExpect(status().isForbidden());
    }
    @Configuration @EnableWebMvc
    static class TestConfig {
        @Bean JwtAuthenticationFilter jwtFilter() { return new JwtAuthenticationFilter(mock(JwtUtil.class)); }
        @Bean Probe endpoints() { return new Probe(); }
    }
    @RestController
    static class Probe {
        @PostMapping("/api/common/auth/register") String register() { return "ok"; }
        @GetMapping("/api/common/region/list") String regions() { return "ok"; }
        @GetMapping("/api/common/chat/history") String history() { return "private"; }
    }
}
