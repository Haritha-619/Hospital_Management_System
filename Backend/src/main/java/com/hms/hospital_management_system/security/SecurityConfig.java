package com.hms.hospital_management_system.security;

import jakarta.servlet.DispatcherType;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    // ==================================================
    // PASSWORD ENCRYPTION
    // ==================================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }

    // ==================================================
    // AUTHENTICATION MANAGER
    // ==================================================

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(provider);
    }

    // ==================================================
    // JWT SECRET KEY
    // ==================================================

    @Bean
    public SecretKey jwtSecretKey(
            @Value("${hms.jwt.secret}") String secret
    ) {

        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {

            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes."
            );
        }

        return new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );
    }

    // ==================================================
    // JWT ENCODER
    // ==================================================

    @Bean
    public JwtEncoder jwtEncoder(SecretKey secretKey) {

        return NimbusJwtEncoder
                .withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    // ==================================================
    // JWT DECODER
    // ==================================================

    @Bean
    public JwtDecoder jwtDecoder(SecretKey secretKey) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(
                        "hms-backend"
                )
        );

        return decoder;
    }

    // ==================================================
    // JWT ROLE CONVERSION
    // ==================================================

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authorities =
                new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                authorities
        );

        return converter;
    }

    // ==================================================
    // SECURITY FILTER CHAIN
    // ==================================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter converter
    ) throws Exception {

        http

                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                .logout(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // ==================================
                        // ERROR DISPATCH
                        // ==================================

                        .dispatcherTypeMatchers(
                                DispatcherType.ERROR
                        ).permitAll()

                        // ==================================
                        // APPLICATION HEALTH
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health"
                        ).permitAll()

                        // ==================================
                        // AUTHENTICATION
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/auth/me"
                        ).authenticated()

                        // ==================================
                        // USER MANAGEMENT
                        // ==================================

                        .requestMatchers(
                                "/api/v1/users",
                                "/api/v1/users/**"
                        ).hasRole("ADMIN")

                        // ==================================
                        // PATIENT MANAGEMENT
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/patients"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/patients",
                                "/api/v1/patients/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR",
                                "NURSE"
                        )

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/patients/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        // ==================================
                        // DEPARTMENT AND DOCTOR MANAGEMENT
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/departments",
                                "/api/v1/doctors"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/departments",
                                "/api/v1/departments/**",
                                "/api/v1/doctors",
                                "/api/v1/doctors/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR",
                                "NURSE"
                        )

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/departments/**",
                                "/api/v1/doctors/**"
                        ).hasRole("ADMIN")

                        // ==================================
                        // APPOINTMENT MANAGEMENT
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/appointments"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/appointments",
                                "/api/v1/appointments/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR"
                        )

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/appointments/*/reschedule"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/appointments/*/cancel"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/appointments/*/complete"
                        ).hasAnyRole(
                                "ADMIN",
                                "DOCTOR"
                        )

                        // ==================================
                        // ELECTRONIC MEDICAL RECORDS
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/medical-records"
                        ).hasRole("DOCTOR")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/medical-records",
                                "/api/v1/medical-records/**"
                        ).hasRole("DOCTOR")

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/medical-records/*/addendum"
                        ).hasRole("DOCTOR")

                        // ==================================
                        // WARD MANAGEMENT - NEW
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/wards"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/wards"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR",
                                "NURSE"
                        )

                        // ==================================
                        // BED MANAGEMENT - NEW
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/beds"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/beds"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR",
                                "NURSE"
                        )

                        // ==================================
                        // PATIENT ADMISSION - NEW
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/admissions"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/admissions",
                                "/api/v1/admissions/*"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST",
                                "DOCTOR"
                        )

                        // ==================================
                        // PATIENT BED TRANSFER - NEW
                        // ==================================

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/admissions/*/transfer"
                        ).hasAnyRole(
                                "ADMIN",
                                "RECEPTIONIST"
                        )

                        // ==================================
                        // PATIENT DISCHARGE - NEW
                        // ==================================

                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/admissions/*/discharge"
                        ).hasRole("DOCTOR")


                                // ==========================================
// LABORATORY MANAGEMENT
// ==========================================

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/v1/lab-tests"
                                ).hasRole("ADMIN")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/v1/lab-tests"
                                ).hasAnyRole(
                                        "ADMIN",
                                        "DOCTOR",
                                        "LAB_STAFF"
                                )

                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/v1/lab-orders"
                                ).hasRole("DOCTOR")

                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/v1/lab-orders",
                                        "/api/v1/lab-orders/*"
                                ).hasAnyRole(
                                        "DOCTOR",
                                        "LAB_STAFF"
                                )

                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/v1/lab-orders/*/collect",
                                        "/api/v1/lab-orders/*/complete"
                                ).hasRole("LAB_STAFF")

                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/v1/lab-orders/*/cancel"
                                ).hasRole("DOCTOR")

                                // ==========================================
// PHARMACY MANAGEMENT
// ==========================================

// Create medicine catalog
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/v1/medicines"
                                ).hasRole("ADMIN")

// View medicine inventory
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/v1/medicines",
                                        "/api/v1/medicines/*"
                                ).hasAnyRole(
                                        "ADMIN",
                                        "DOCTOR",
                                        "PHARMACIST"
                                )

// Restock medicine
                                .requestMatchers(
                                        HttpMethod.PATCH,
                                        "/api/v1/medicines/*/restock"
                                ).hasAnyRole(
                                        "ADMIN",
                                        "PHARMACIST"
                                )

// Retrieve prescription information
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/v1/pharmacy/prescriptions/*"
                                ).hasRole("PHARMACIST")

// Dispense prescribed medicine
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/v1/medicines/*/dispense"
                                ).hasRole("PHARMACIST")

// View stock transaction history
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/v1/medicines/*/history"
                                ).hasRole("PHARMACIST")


                        // ==================================
                        // DENY ALL UNDEFINED ENDPOINTS
                        // ==================================

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        converter
                                )
                        )
                );

        return http.build();
    }
}