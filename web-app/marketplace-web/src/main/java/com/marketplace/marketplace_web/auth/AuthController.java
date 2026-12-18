package com.marketplace.marketplace_web.auth;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import com.marketplace.marketplace_web.user.User;

@Controller
public class AuthController {
    private final RegistrationService registration;
    private final PasswordRecoveryService recovery;
    private final GoogleAccountService googleAccounts;
    private final GoogleOAuthSuccessHandler googleSuccess;
    private final PolicyConsentService consents;
    private final boolean googleLoginEnabled;
    public AuthController(RegistrationService registration, PasswordRecoveryService recovery,
                          GoogleAccountService googleAccounts, GoogleOAuthSuccessHandler googleSuccess, PolicyConsentService consents,
                          @Value("${google.oauth.enabled:false}") boolean googleLoginEnabled) {
        this.registration = registration; this.recovery=recovery; this.googleAccounts=googleAccounts;
        this.googleSuccess=googleSuccess; this.consents=consents; this.googleLoginEnabled=googleLoginEnabled;
    }

    @GetMapping("/login") public String login(Model model) { model.addAttribute("googleLoginEnabled", googleLoginEnabled); return "auth/login"; }

    @PostMapping("/oauth2/consent/google")
    public String acceptGooglePolicies(@org.springframework.web.bind.annotation.RequestParam(defaultValue="false") boolean acceptPolicies,
                                       HttpSession session, RedirectAttributes flash) {
        if (!googleLoginEnabled) return "redirect:/login?googleError";
        if (!acceptPolicies) {
            flash.addFlashAttribute("notice", "Please accept the Terms of Service and Privacy Policy to continue.");
            return "redirect:/login?policyRequired";
        }
        session.setAttribute(PolicyConsentService.SESSION_ACCEPTED, true);
        return "redirect:/oauth2/authorization/google";
    }

@GetMapping("/forgot-password") public String forgot() { return "auth/forgot-password"; }

    @PostMapping("/forgot-password")
    public String sendReset(@org.springframework.web.bind.annotation.RequestParam String email, RedirectAttributes flash) {
        try { recovery.sendCode(email); flash.addFlashAttribute("notice", "If this email is linked to an account and email delivery is enabled, a reset code has been sent. It expires in 15 minutes. If it does not arrive, use the 6-digit recovery code saved at sign-up."); }
        catch (IllegalStateException ex) { flash.addFlashAttribute("notice", ex.getMessage()+" Or use your saved recovery code."); }
        return "redirect:/reset-password?email="+java.net.URLEncoder.encode(email == null ? "" : email.trim(), java.nio.charset.StandardCharsets.UTF_8);
    }

    @GetMapping("/reset-password") public String resetPage(@org.springframework.web.bind.annotation.RequestParam(defaultValue="") String email, Model model) { model.addAttribute("email",email); return "auth/reset-password"; }

    @PostMapping("/reset-password")
    public String reset(@org.springframework.web.bind.annotation.RequestParam String email,
                        @org.springframework.web.bind.annotation.RequestParam String code,
                        @org.springframework.web.bind.annotation.RequestParam String password,
                        @org.springframework.web.bind.annotation.RequestParam String confirmPassword,
                        Model model, RedirectAttributes flash) {
        try { recovery.reset(email,code,password,confirmPassword); flash.addFlashAttribute("notice","Password reset successfully. Sign in with your new password."); return "redirect:/login"; }
        catch (IllegalArgumentException ex) { model.addAttribute("email",email); model.addAttribute("error",ex.getMessage()); return "auth/reset-password"; }
    }

    @GetMapping("/signup")
    public String signup(Model model) {
        model.addAttribute("googleLoginEnabled", googleLoginEnabled);
        if (!model.containsAttribute("signupForm")) model.addAttribute("signupForm", new SignupForm());
        return "auth/signup";
    }

    @GetMapping("/signup/google/complete")
    public String completeGoogleSignup(HttpSession session, Model model) {
        GoogleAccountService.GoogleIdentity identity = (GoogleAccountService.GoogleIdentity) session.getAttribute(GoogleOAuthSuccessHandler.PENDING_IDENTITY);
        if (identity == null) return "redirect:/login?googleError";
        model.addAttribute("googleName", identity.name());
        model.addAttribute("googleEmail", identity.email());
        return "auth/google-complete";
    }

    @PostMapping("/signup/google/complete")
    public String saveGoogleSignup(@org.springframework.web.bind.annotation.RequestParam String studentId,
                                   @org.springframework.web.bind.annotation.RequestParam(defaultValue="false") boolean acceptPolicies,
                                   HttpServletRequest request, Model model, RedirectAttributes flash) {
        GoogleAccountService.GoogleIdentity identity = (GoogleAccountService.GoogleIdentity) request.getSession().getAttribute(GoogleOAuthSuccessHandler.PENDING_IDENTITY);
        if (identity == null) return "redirect:/login?googleError";
        if (!acceptPolicies) {
            model.addAttribute("googleName", identity.name());
            model.addAttribute("googleEmail", identity.email());
            model.addAttribute("error", "Please accept the Terms of Service and Privacy Policy to create an account.");
            return "auth/google-complete";
        }
        try {
            User user = googleAccounts.completeRegistration(identity, studentId);
            request.getSession().removeAttribute(GoogleOAuthSuccessHandler.PENDING_IDENTITY);
            googleSuccess.signIn(request, user.getEmail());
            flash.addFlashAttribute("notice", "Your account is ready. Add or update the rest of your profile any time.");
            return "redirect:/";
        } catch (IllegalArgumentException exception) {
            model.addAttribute("googleName", identity.name());
            model.addAttribute("googleEmail", identity.email());
            model.addAttribute("error", exception.getMessage());
            return "auth/google-complete";
        }
    }

    @PostMapping("/signup")
    public String register(@Valid @ModelAttribute SignupForm signupForm, BindingResult result,
                           @org.springframework.web.bind.annotation.RequestParam(defaultValue="false") boolean acceptPolicies,
                           Model model, RedirectAttributes flash) {
        if (!acceptPolicies) {
            model.addAttribute("googleLoginEnabled", googleLoginEnabled);
            model.addAttribute("error", "Please accept the Terms of Service and Privacy Policy to create an account.");
            return "auth/signup";
        }
        if (result.hasErrors()) {
            model.addAttribute("googleLoginEnabled", googleLoginEnabled);
            model.addAttribute("error", "Please complete all fields correctly. Your password needs an uppercase letter, a lowercase letter, a number, and a symbol.");
            return "auth/signup";
        }
        try {
            String recoveryCode = registration.register(signupForm.getName(), signupForm.getStudentId(), signupForm.getEmail(),
                    signupForm.getPassword(), signupForm.getConfirmPassword());
            consents.record(signupForm.getEmail().trim().toLowerCase(java.util.Locale.ROOT), "EMAIL_SIGNUP");
            flash.addFlashAttribute("recoveryCode", recoveryCode);
            return "redirect:/login?created";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("googleLoginEnabled", googleLoginEnabled);
            model.addAttribute("error", ex.getMessage());
            return "auth/signup";
        }
    }
}
