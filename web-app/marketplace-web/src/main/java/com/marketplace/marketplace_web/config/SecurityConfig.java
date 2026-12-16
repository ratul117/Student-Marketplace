package com.marketplace.marketplace_web.config;

import com.marketplace.marketplace_web.auth.MarketplaceUserDetailsService;
import com.marketplace.marketplace_web.auth.MarketplacePasswordEncoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new MarketplacePasswordEncoder(); }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, MarketplaceUserDetailsService users) throws Exception {
        http.userDetailsService(users)
            .csrf(csrf -> csrf.ignoringRequestMatchers("/payments/sslcommerz/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/signup", "/css/**", "/images/**", "/uploads/**", "/forgot-password", "/reset-password", "/payments/**", "/error", "/help", "/notifications/poll").permitAll()
                .requestMatchers("/products/new", "/products/*/edit", "/products/*/delete", "/products/*/save", "/products/*/reviews", "/products/*/report", "/my-products", "/my-purchases", "/my-sales/**", "/contact-admin", "/privacy-safety/**", "/saved/**", "/checkout/**", "/messages/**", "/notifications/**", "/profile/**", "/account/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/products/*").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").usernameParameter("email").passwordParameter("password")
                .defaultSuccessUrl("/", true).permitAll())
            .logout(logout -> logout.logoutSuccessUrl("/").permitAll());
        return http.build();
    }
}
