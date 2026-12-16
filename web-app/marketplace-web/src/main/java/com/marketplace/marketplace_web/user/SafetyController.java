package com.marketplace.marketplace_web.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SafetyController {
    private final JdbcTemplate jdbc;
    public SafetyController(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @GetMapping("/privacy-safety") public String page(Authentication auth,Model model){String me=auth.getName();model.addAttribute("blocks",jdbc.queryForList("select b.blocked_email,u.name, b.created_at from user_blocks b left join users u on lower(u.email)=lower(b.blocked_email) where lower(b.blocker_email)=lower(?) order by b.created_at desc",me));model.addAttribute("reports",jdbc.queryForList("select reason,status,created_at from user_reports where lower(reporter_email)=lower(?) order by id desc limit 50",me));return "privacy-safety";}
    @PostMapping("/privacy-safety/unblock") public String unblock(@RequestParam String email,Authentication auth,RedirectAttributes flash){jdbc.update("delete from user_blocks where lower(blocker_email)=lower(?) and lower(blocked_email)=lower(?)",auth.getName(),email);flash.addFlashAttribute("notice","User unblocked.");return "redirect:/privacy-safety";}
}
