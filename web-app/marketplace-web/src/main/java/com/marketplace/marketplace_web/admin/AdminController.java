package com.marketplace.marketplace_web.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.beans.factory.annotation.Value;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final JdbcTemplate jdbc;
    private final String adminEmail;
    public AdminController(JdbcTemplate jdbc,@Value("${marketplace.admin-email:admin01@email.com}")String adminEmail) { this.jdbc = jdbc; this.adminEmail=adminEmail.trim(); }

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("users", jdbc.queryForList("select id,name,email,role,is_disabled,campus,department from users order by id desc"));
        model.addAttribute("products", jdbc.queryForList("select id,name,category,price,seller_email,listing_state,listing_status,is_sold from products order by id desc"));
        model.addAttribute("reports", jdbc.queryForList("select id,reporter_email,reported_email,product_id,reason,status,created_at from user_reports order by created_at desc limit 50"));
        model.addAttribute("orders", jdbc.queryForList("select o.id,o.product_id,p.name product_name,b.name buyer_name,b.email buyer_email,s.name seller_name,s.email seller_email,o.amount,o.payment_method,o.status,o.created_at,(select m.message from chat_messages m where m.product_id=o.product_id and lower(m.sender_email)=lower(o.buyer_email) and m.message_type='PURCHASE_REQUEST' order by m.id desc limit 1) buyer_message from marketplace_orders o join products p on p.id=o.product_id join users b on lower(b.email)=lower(o.buyer_email) join users s on lower(s.email)=lower(o.seller_email) order by o.id desc limit 100"));
        model.addAttribute("audit", jdbc.queryForList("select actor_email,action,target_type,target_ref,created_at from admin_audit_log order by id desc limit 50"));
        model.addAttribute("userCount", jdbc.queryForObject("select count(*) from users", Long.class));
        model.addAttribute("listingCount", jdbc.queryForObject("select count(*) from products where is_sold=false", Long.class));
        model.addAttribute("openReports", jdbc.queryForObject("select count(*) from user_reports where status='OPEN'", Long.class));
        model.addAttribute("orderCount", jdbc.queryForObject("select count(*) from marketplace_orders", Long.class));
        return "admin/dashboard";
    }

    @GetMapping("/orders")
    public String orders(Model model){model.addAttribute("orders",jdbc.queryForList("select o.id,o.product_id,p.name product_name,b.name buyer_name,b.email buyer_email,s.name seller_name,s.email seller_email,o.amount,o.payment_method,o.status,o.created_at,(select m.message from chat_messages m where m.product_id=o.product_id and lower(m.sender_email)=lower(o.buyer_email) and m.message_type='PURCHASE_REQUEST' order by m.id desc limit 1) buyer_message from marketplace_orders o join products p on p.id=o.product_id join users b on lower(b.email)=lower(o.buyer_email) join users s on lower(s.email)=lower(o.seller_email) order by o.id desc limit 100"));return "admin/orders";}

    @GetMapping("/support")
    public String support(Model model){model.addAttribute("messages",jdbc.queryForList("select m.id,m.sender_email,m.recipient_email,m.message,m.created_at,u.name sender_name from support_messages m join users u on lower(u.email)=lower(m.sender_email) where lower(m.recipient_email)=lower(?) or lower(m.sender_email)=lower(?) order by m.id desc limit 100",adminEmail,adminEmail));return "admin/support";}

    @PostMapping("/support/{id}/reply")
    public String replySupport(@PathVariable long id,@RequestParam String message,Authentication auth,RedirectAttributes flash){String clean=message==null?"":message.trim();var rows=jdbc.queryForList("select sender_email,recipient_email from support_messages where id=?",id);if(rows.isEmpty()||clean.isBlank()||clean.length()>3000){flash.addFlashAttribute("notice","Message could not be sent.");return "redirect:/admin/support";}var row=rows.get(0);String sender=String.valueOf(row.get("SENDER_EMAIL")),recipient=String.valueOf(row.get("RECIPIENT_EMAIL"));String user=sender.equalsIgnoreCase(adminEmail)?recipient:sender;if(!sender.equalsIgnoreCase(adminEmail)&&!recipient.equalsIgnoreCase(adminEmail)){flash.addFlashAttribute("notice","This support conversation does not belong to the admin.");return "redirect:/admin/support";}jdbc.update("insert into support_messages(sender_email,recipient_email,message) values (?,?,?)",auth.getName(),user,clean);jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",user,"SUPPORT_REPLY","Marketplace admin replied to your support message.");jdbc.update("insert into admin_audit_log(actor_email,action,target_type,target_ref) values (?,?,?,?)",auth.getName(),"Replied to private support","SUPPORT",String.valueOf(id));flash.addFlashAttribute("notice","Reply sent.");return "redirect:/admin/support";}

    @PostMapping("/users/{id}/suspend")
    public String toggleSuspend(@PathVariable long id, Authentication auth, RedirectAttributes flash) {
        var rows = jdbc.queryForList("select email,role,is_disabled from users where id=?", id);
        if (rows.isEmpty()) { flash.addFlashAttribute("notice", "Account not found."); return "redirect:/admin"; }
        var user = rows.get(0); String email = String.valueOf(user.get("EMAIL"));
        if ("ADMIN".equalsIgnoreCase(String.valueOf(user.get("ROLE"))) || email.equalsIgnoreCase(auth.getName())) {
            flash.addFlashAttribute("notice", "The admin account cannot be suspended."); return "redirect:/admin";
        }
        boolean disabled = Boolean.TRUE.equals(user.get("IS_DISABLED"));
        jdbc.update("update users set is_disabled=? where id=?", !disabled, id);
        audit(auth.getName(), disabled ? "Reactivated account" : "Suspended account", "USER", email);
        flash.addFlashAttribute("notice", disabled ? "Account reactivated." : "Account suspended.");
        return "redirect:/admin";
    }

    @PostMapping("/listings/{id}/remove")
    public String removeListing(@PathVariable long id, Authentication auth, RedirectAttributes flash) {
        var rows = jdbc.queryForList("select name,seller_email from products where id=?", id);
        if (rows.isEmpty()) { flash.addFlashAttribute("notice", "Listing not found."); return "redirect:/admin"; }
        var product = rows.get(0); String title=String.valueOf(product.get("NAME"));
        jdbc.update("update products set listing_state='REMOVED', listing_status='REMOVED' where id=?", id);
        audit(auth.getName(), "Removed listing", "PRODUCT", id + ": " + title);
        flash.addFlashAttribute("notice", "Listing removed.");
        return "redirect:/admin";
    }

    @PostMapping("/reports/{id}/close")
    public String closeReport(@PathVariable long id, Authentication auth, RedirectAttributes flash) {
        int changed = jdbc.update("update user_reports set status='REVIEWED' where id=?", id);
        if (changed > 0) audit(auth.getName(), "Reviewed user report", "REPORT", String.valueOf(id));
        flash.addFlashAttribute("notice", changed > 0 ? "Report marked as reviewed." : "Report not found.");
        return "redirect:/admin";
    }

    private void audit(String actor, String action, String type, String ref) {
        jdbc.update("insert into admin_audit_log(actor_email,action,target_type,target_ref) values (?,?,?,?)", actor, action, type, ref);
    }
}
