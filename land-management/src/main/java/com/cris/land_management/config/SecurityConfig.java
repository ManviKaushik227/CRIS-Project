package com.cris.land_management.config;

import com.cris.land_management.security.JwtAuthenticationFilter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/designations").permitAll()
                        .requestMatchers("/api/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/land-assets/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")

                        .requestMatchers(HttpMethod.POST, "/api/land-assets")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PUT, "/api/land-assets/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PATCH, "/api/land-assets/**")
                        .hasAnyRole("ADMIN", "OFFICER")


                        .requestMatchers(HttpMethod.GET, "/api/encroachments/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")

                        .requestMatchers(HttpMethod.POST, "/api/encroachments")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PUT, "/api/encroachments/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PATCH, "/api/encroachments/**")
                        .hasAnyRole("ADMIN", "OFFICER")


                        .requestMatchers(HttpMethod.GET, "/api/vacant-lands/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")

                        .requestMatchers(HttpMethod.POST, "/api/vacant-lands")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PUT, "/api/vacant-lands/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PATCH, "/api/vacant-lands/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        // Land Acquisition APIs
                        .requestMatchers(HttpMethod.GET, "/api/land-acquisitions/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")

                        .requestMatchers(HttpMethod.POST, "/api/land-acquisitions")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PUT, "/api/land-acquisitions/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.PATCH, "/api/land-acquisitions/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.GET, "/api/documents/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")

                        .requestMatchers(HttpMethod.POST, "/api/documents")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers(HttpMethod.DELETE, "/api/documents/**")
                        .hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/wayleaves/**").hasAnyRole("ADMIN", "OFFICER", "VIEWER")
                        .requestMatchers("/api/wayleaves/**").hasAnyRole("ADMIN", "OFFICER")

                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/boundaries/**", "/api/gis/**").hasAnyRole("ADMIN","OFFICER","VIEWER")
                        .requestMatchers("/api/boundaries/**", "/api/gis/**").hasAnyRole("ADMIN","OFFICER")

                        .requestMatchers("/lsps-reports.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/lsps-reports/**")
                        .hasAnyRole("ADMIN", "OFFICER", "VIEWER")
                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}