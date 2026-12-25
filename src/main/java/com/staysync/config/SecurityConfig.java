package com.staysync.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        .requestMatchers("/", "/dashboard").hasAnyRole("ADMIN", "RECEPTIONIST", "HOUSEKEEPING")
                        .requestMatchers("/rooms/**").hasAnyRole("ADMIN", "RECEPTIONIST", "HOUSEKEEPING")
                        .requestMatchers("/guests/**", "/reservations/**", "/front-desk/**", "/invoices/**", "/payments/**", "/amenities/**")
                                .hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers("/housekeeping/**", "/maintenance/**")
                                .hasAnyRole("ADMIN", "HOUSEKEEPING")
                        .requestMatchers("/pricing-rules/**", "/reports/**", "/settings/**", "/audit-logs/**", "/shifts/**", "/users/**")
                                .hasRole("ADMIN")
                        .requestMatchers("/api/v1/rooms/**").hasAnyRole("ADMIN", "RECEPTIONIST", "HOUSEKEEPING")
                        .requestMatchers("/api/v1/reservations/**", "/api/v1/reception/**").hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers("/api/v1/pricing-rules/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}
