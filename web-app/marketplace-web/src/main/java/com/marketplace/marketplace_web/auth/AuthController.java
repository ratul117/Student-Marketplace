package com.marketplace.marketplace_web.auth;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    private final RegistrationService registration;
    private final PasswordRecoveryService recovery;
    public AuthController(RegistrationService registration, PasswordRecoveryService recovery) { this.registration = registration; this.recovery=recovery; }

    @GetMapping("/login") public String login() { return "auth/login"; }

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
        if (!model.containsAttribute("signupForm")) model.addAttribute("signupForm", new SignupForm());
        return "auth/signup";
    }

    @PostMapping("/signup")
    public String register(@Valid @ModelAttribute SignupForm signupForm, BindingResult result,
                           Model model, RedirectAttributes flash) {
        if (result.hasErrors()) {
            model.addAttribute("error", "Please complete all fields correctly. Your password needs an uppercase letter, a lowercase letter, a number, and a symbol.");
            return "auth/signup";
        }
        try {
            String recoveryCode = registration.register(signupForm.getName(), signupForm.getStudentId(), signupForm.getEmail(),
                    signupForm.getPassword(), signupForm.getConfirmPassword());
            flash.addFlashAttribute("recoveryCode", recoveryCode);
            return "redirect:/login?created";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/signup";
        }
    }
}
