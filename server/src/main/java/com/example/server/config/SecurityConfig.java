package com.example.server.config;

import com.example.server.repository.UserRepo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Load users from database (users + user_roles tables)
     */
    @Bean
    public UserDetailsService userDetailsService(UserRepo userRepo) {
        return username -> userRepo.findByUsername(username)
                .map(u -> new org.springframework.security.core.userdetails.User(
                        u.getUsername(),
                        u.getPasswordHash(),
                        u.getRoles().stream()
                                .map(SimpleGrantedAuthority::new)
                                .collect(Collectors.toSet())
                ))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // For a REST-ish API and actuator checks
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth
                // Actuator: allow basic health checks without auth
                .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                // Your public endpoints
                .requestMatchers("/health", "/auth/register", "/auth/login").permitAll()

                // Preflight (optional but avoids CORS pain)
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // Admin area example
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Everything else secured
                .anyRequest().authenticated()
            )

            // Enables curl -u user:pass for secured endpoints (if you need it)
            .httpBasic(Customizer.withDefaults())

            // Session/form login endpoint (no redirects)
            .formLogin(form -> form
                .loginProcessingUrl("/auth/login")
                .successHandler((req, res, authentication) -> {
                    res.setStatus(200);
                    res.setContentType("text/plain");
                    res.getWriter().write("OK");
                })
                .failureHandler((req, res, ex) -> {
                    res.setStatus(401);
                    res.setContentType("text/plain");
                    res.getWriter().write("FAIL");
                })
                .permitAll()
            )

            // REST-style errors (no HTML login pages)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> res.sendError(401, "Unauthorized"))
                .accessDeniedHandler((req, res, e) -> res.sendError(403, "Forbidden"))
            )

            .logout(logout -> logout
                .logoutUrl("/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
            );

        return http.build();
    }
}
