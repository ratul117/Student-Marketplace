package com.marketplace.marketplace_web.config;

import com.marketplace.marketplace_web.auth.MarketplaceUserDetailsService;
import com.marketplace.marketplace_web.auth.MarketplacePasswordEncoder;
import com.marketplace.marketplace_web.auth.LoginDeviceSuccessHandler;
import com.marketplace.marketplace_web.auth.LoginPolicyConsentFilter;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import com.marketplace.marketplace_web.auth.GoogleOAuthSuccessHandler;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new MarketplacePasswordEncoder(); }

    @Bean SessionRegistry sessionRegistry(){return new SessionRegistryImpl();}
    @Bean static HttpSessionEventPublisher httpSessionEventPublisher(){return new HttpSessionEventPublisher();}

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, MarketplaceUserDetailsService users, LoginDeviceSuccessHandler loginSuccess, SessionRegistry sessions,
                                            ObjectProvider<ClientRegistrationRepository> googleRegistrations,
                                            GoogleOAuthSuccessHandler googleSuccess) throws Exception {
        http.userDetailsService(users)
            .csrf(csrf -> csrf.ignoringRequestMatchers("/payments/sslcommerz/**"))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/signup", "/signup/google/**", "/css/**", "/images/**", "/uploads/**", "/forgot-password", "/reset-password", "/terms", "/privacy-policy", "/oauth2/consent/google", "/payments/**", "/error", "/help", "/notifications/poll").permitAll()
                .requestMatchers("/products/new", "/products/*/edit", "/products/*/delete", "/products/*/save", "/products/*/reviews", "/products/*/report", "/my-products", "/my-purchases", "/my-sales/**", "/contact-admin", "/privacy-safety/**", "/saved/**", "/checkout/**", "/messages/**", "/notifications/**", "/profile/**", "/account/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/products/*").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/students/*").permitAll()
                .anyRequest().authenticated())
            .formLogin(form -> form.loginPage("/login").usernameParameter("email").passwordParameter("password")
                .successHandler(loginSuccess).permitAll())
            .sessionManagement(sessionsConfig -> sessionsConfig.maximumSessions(8).sessionRegistry(sessions))
            .logout(logout -> logout.logoutSuccessUrl("/").permitAll());
        http.addFilterBefore(new LoginPolicyConsentFilter(), UsernamePasswordAuthenticationFilter.class);
        if (googleRegistrations.getIfAvailable() != null) {
            http.oauth2Login(oauth -> oauth.loginPage("/login").successHandler(googleSuccess)
                    .failureUrl("/login?googleError"));
        }
        return http.build();
    }
}