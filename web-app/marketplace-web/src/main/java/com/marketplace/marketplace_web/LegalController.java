package com.marketplace.marketplace_web;

import com.marketplace.marketplace_web.auth.PolicyConsentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LegalController {
    @GetMapping("/terms")
    public String terms(Model model) {
        model.addAttribute("policyVersion", PolicyConsentService.TERMS_VERSION);
        return "legal/terms";
    }

    @GetMapping("/privacy-policy")
    public String privacy(Model model) {
        model.addAttribute("policyVersion", PolicyConsentService.PRIVACY_VERSION);
        return "legal/privacy-policy";
    }
}