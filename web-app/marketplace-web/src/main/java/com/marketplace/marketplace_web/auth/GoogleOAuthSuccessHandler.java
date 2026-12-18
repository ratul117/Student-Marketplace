package com.marketplace.marketplace_web.auth;

import com.marketplace.marketplace_web.user.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Locale;
import java.util.Map;

@Component
public class GoogleOAuthSuccessHandler implements AuthenticationSuccessHandler {
    public static final String PENDING_IDENTITY = "GOOGLE_SIGNUP_IDENTITY";
    private final GoogleAccountService accounts;
    private final UserDetailsService users;
    private final LoginDeviceTracker devices;
    private final SessionRegistry sessions;
    private final PolicyConsentService consents;

    public GoogleOAuthSuccessHandler(GoogleAccountService accounts, UserDetailsService users,
                                    LoginDeviceTracker devices, SessionRegistry sessions,
                                    PolicyConsentService consents) {
        this.accounts = accounts;
        this.users = users;
        this.devices = devices;
        this.sessions = sessions;
        this.consents = consents;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        HttpSession consentSession = request.getSession(false);
        if (consentSession == null || !Boolean.TRUE.equals(consentSession.getAttribute(PolicyConsentService.SESSION_ACCEPTED))) {
            clearAppAuthentication(request);
            response.sendRedirect("/login?policyRequired");
            return;
        }
        if (!(authentication.getPrincipal() instanceof OAuth2User principal)) {
            clearAppAuthentication(request);
            response.sendRedirect("/login?googleError");
            return;
        }
        Map<String, Object> attributes = principal.getAttributes();
        Object verified = attributes.get("email_verified");
        boolean emailVerified = Boolean.TRUE.equals(verified) || "true".equalsIgnoreCase(String.valueOf(verified));
        String email = attributes.get("email") instanceof String value ? value.trim().toLowerCase(Locale.ROOT) : "";
        String subject = attributes.get("sub") instanceof String value ? value : "";
        String name = attributes.get("name") instanceof String value ? value : "";
        if (!emailVerified || email.isBlank() || subject.isBlank()) {
            clearAppAuthentication(request);
            response.sendRedirect("/login?googleError");
            return;
        }

        GoogleAccountService.GoogleIdentity identity = new GoogleAccountService.GoogleIdentity(subject, email, name);
        try {
            User user = accounts.signInOrLink(identity);
            if (user == null) {
                request.getSession(true).setAttribute(PENDING_IDENTITY, identity);
                clearAppAuthentication(request);
                response.sendRedirect("/signup/google/complete");
                return;
            }
            signIn(request, user.getEmail());
            response.sendRedirect("/");
        } catch (RuntimeException exception) {
            clearAppAuthentication(request);
            response.sendRedirect("/login?googleError");
        }
    }

    public void signIn(HttpServletRequest request, String email) {
        UserDetails details = users.loadUserByUsername(email);
        UsernamePasswordAuthenticationToken appAuthentication = UsernamePasswordAuthenticationToken.authenticated(
                details, null, details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(appAuthentication);
        SecurityContextHolder.setContext(context);
        var session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        sessions.registerNewSession(session.getId(), details);
        devices.recordSuccessfulSignIn(request, email, null);
        consents.record(email, "GOOGLE_SIGN_IN");
        session.removeAttribute(PolicyConsentService.SESSION_ACCEPTED);
    }

    private void clearAppAuthentication(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        if (request.getSession(false) != null) {
            request.getSession(false).removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        }
    }
}