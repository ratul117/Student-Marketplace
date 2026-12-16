package com.marketplace.marketplace_web.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ContactAdminController {
    private final JdbcTemplate jdbc;
    private final String adminEmail;
    public ContactAdminController(JdbcTemplate jdbc,@Value("${marketplace.admin-email:admin01@email.com}")String adminEmail){this.jdbc=jdbc;this.adminEmail=adminEmail.trim();}
    @GetMapping("/contact-admin")
    public String page(Authentication auth,Model model){String me=auth.getName();model.addAttribute("messages",jdbc.queryForList("select message,created_at,case when lower(sender_email)=lower(?) then true else false end mine from support_messages where lower(sender_email)=lower(?) or lower(recipient_email)=lower(?) order by id",me,me,me));model.addAttribute("adminReady",jdbc.queryForObject("select count(*) from users where lower(email)=lower(?)",Integer.class,adminEmail)>0);return "contact-admin";}
    @PostMapping("/contact-admin")
    public String send(@RequestParam String message,Authentication auth,RedirectAttributes flash){String clean=message==null?"":message.trim();if(clean.isBlank()||clean.length()>3000){flash.addFlashAttribute("notice","Message must be between 1 and 3,000 characters.");return "redirect:/contact-admin";}if(jdbc.queryForObject("select count(*) from users where lower(email)=lower(?)",Integer.class,adminEmail)==0){flash.addFlashAttribute("notice","The admin account is not available in the web database yet.");return "redirect:/contact-admin";}jdbc.update("insert into support_messages(sender_email,recipient_email,message) values (?,?,?)",auth.getName(),adminEmail,clean);jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",adminEmail,"SUPPORT_MESSAGE","A student sent a private support message.");flash.addFlashAttribute("notice","Your private message has been sent to the admin.");return "redirect:/contact-admin";}
}
