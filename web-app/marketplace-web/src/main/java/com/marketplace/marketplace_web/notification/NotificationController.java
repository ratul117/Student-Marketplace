package com.marketplace.marketplace_web.notification;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import java.util.Map;

@Controller
public class NotificationController {
    private final JdbcTemplate jdbc;
    public NotificationController(JdbcTemplate jdbc){this.jdbc=jdbc;}
    @GetMapping("/notifications/poll")
    @ResponseBody
    public Map<String,Object> poll(Authentication auth, @RequestParam(defaultValue="0") long afterId) {
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return Map.of("unreadNotifications", 0, "unreadMessages", 0, "latestId", 0, "items", List.of());
        }
        String email = auth.getName();
        Integer unreadNotifications = jdbc.queryForObject(
                "select count(*) from notifications where lower(recipient_email)=lower(?) and is_read=false", Integer.class, email);
        Integer unreadMessages = jdbc.queryForObject(
                "select count(*) from chat_messages where lower(recipient_email)=lower(?) and is_read=false", Integer.class, email);
        Long latestId = jdbc.queryForObject(
                "select coalesce(max(id),0) from notifications where lower(recipient_email)=lower(?)", Long.class, email);
        List<Map<String,Object>> items = afterId <= 0 ? List.of() : jdbc.queryForList(
                "select id,type,message,product_id,product_name from notifications " +
                        "where lower(recipient_email)=lower(?) and id>? order by id asc limit 15", email, afterId);
        return Map.of("unreadNotifications", unreadNotifications == null ? 0 : unreadNotifications,
                "unreadMessages", unreadMessages == null ? 0 : unreadMessages,
                "latestId", latestId == null ? 0 : latestId, "items", items);
    }

    @GetMapping("/notifications") public String notifications(Authentication auth,Model model){model.addAttribute("notifications",jdbc.queryForList("select id,type,product_id,product_name,message,created_at,is_read from notifications where lower(recipient_email)=lower(?) order by id desc limit 100",auth.getName()));return "notifications";}
    @PostMapping("/notifications/{id}/read") public String read(@PathVariable long id,Authentication auth,RedirectAttributes flash){jdbc.update("update notifications set is_read=true where id=? and lower(recipient_email)=lower(?)",id,auth.getName());return "redirect:/notifications";}
    @PostMapping("/notifications/read-all") public String readAll(Authentication auth,RedirectAttributes flash){jdbc.update("update notifications set is_read=true where lower(recipient_email)=lower(?)",auth.getName());flash.addFlashAttribute("notice","All notifications marked as read.");return "redirect:/notifications";}
}
