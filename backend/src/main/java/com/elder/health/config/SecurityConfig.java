package com.elder.health.config;

import com.elder.health.security.CompatiblePasswordEncoder;
import com.elder.health.security.JwtAuthenticationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.POST, "/api/common/auth/login", "/api/common/auth/register").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/common/region/**", "/api/common/file/view/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/common/region/**").hasAnyRole("COMMUNITY_ADMIN", "SUPER_ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/common/region/**").hasAnyRole("COMMUNITY_ADMIN", "SUPER_ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/common/region/**").hasAnyRole("COMMUNITY_ADMIN", "SUPER_ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/common/region/**").hasAnyRole("COMMUNITY_ADMIN", "SUPER_ADMIN")
                .requestMatchers("/api/common/**").authenticated()
                .requestMatchers("/ws/**").permitAll()
                .requestMatchers("/api/elder/announcements/**").hasAnyRole("ELDER", "FAMILY", "VOLUNTEER")
                .requestMatchers("/api/elder/**").hasRole("ELDER")
                .requestMatchers("/api/family/**").hasAnyRole("FAMILY", "ELDER")
                .requestMatchers("/api/volunteer/**").hasRole("VOLUNTEER")
                .requestMatchers("/api/community/**").hasAnyRole("COMMUNITY_ADMIN", "SUPER_ADMIN")
                .requestMatchers("/api/admin/**").hasRole("SUPER_ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new CompatiblePasswordEncoder();
    }
}
