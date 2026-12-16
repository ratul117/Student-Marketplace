package com.marketplace.marketplace_web.auth;

import com.marketplace.marketplace_web.user.User;
import com.marketplace.marketplace_web.user.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketplaceUserDetailsService implements UserDetailsService {
    private final UserRepository users;

    public MarketplaceUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = users.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        String role = user.getRole() == null ? "STUDENT" : user.getRole().trim().toUpperCase();
        if (role.startsWith("ROLE_")) role = role.substring(5);
        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
                .password(user.getPassword())
                .roles(role)
                .disabled(user.isDisabled())
                .build();
    }
}
