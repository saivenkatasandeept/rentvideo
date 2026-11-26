package com.rentvideo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ObjectMapper mapper) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // ---- Public endpoints ----
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers("/error").permitAll()
                        // ---- Private endpoints ----
                        // Login: client sends Basic Auth credentials, 401 if invalid
                        .requestMatchers(HttpMethod.GET, "/api/auth/login").authenticated()
                        // Any authenticated user can browse videos
                        .requestMatchers(HttpMethod.GET, "/api/videos", "/api/videos/**")
                        .hasAnyRole("CUSTOMER", "ADMIN")
                        // Only ADMIN can manage videos
                        .requestMatchers(HttpMethod.POST, "/api/videos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/videos/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/videos/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint(mapper)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint(mapper))
                        .accessDeniedHandler(accessDeniedHandler(mapper)));
        return http.build();
    }

    private AuthenticationEntryPoint entryPoint(ObjectMapper mapper) {
        return (request, response, authException) -> {
            response.setHeader("WWW-Authenticate", "Basic realm=\"RentVideo\"");
            writeError(mapper, request, response, 401, "Unauthorized",
                    "Authentication required or invalid credentials");
        };
    }

    private AccessDeniedHandler accessDeniedHandler(ObjectMapper mapper) {
        return (request, response, ex) ->
                writeError(mapper, request, response, 403, "Forbidden",
                        "You do not have permission to access this resource");
    }

    private void writeError(ObjectMapper mapper, HttpServletRequest request, HttpServletResponse response,
                            int status, String error, String message) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message);
        body.put("path", request.getRequestURI());
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getWriter(), body);
    }
}
