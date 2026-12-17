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
    public String dashboard(@RequestParam(defaultValue="") String userQ,@RequestParam(defaultValue="") String listingQ,Authentication auth,Model model) {
        audit(auth.getName(),"Viewed admin dashboard","ADMIN","overview");
        String userTerm="%"+userQ.trim()+"%", listingTerm="%"+listingQ.trim()+"%";
        model.addAttribute("userQ",userQ);model.addAttribute("listingQ",listingQ);
        model.addAttribute("users", jdbc.queryForList("select id,name,email,student_id,role,is_disabled,campus,department,phone,study_year,student_verified from users where lower(name) like lower(?) or lower(email) like lower(?) or lower(coalesce(campus,'')) like lower(?) order by id desc limit 200",userTerm,userTerm,userTerm));
        model.addAttribute("products", jdbc.queryForList("select id,name,category,price,seller_email,listing_state,listing_status,is_sold,featured,view_count from products where lower(name) like lower(?) or lower(category) like lower(?) or lower(seller_email) like lower(?) order by id desc limit 200",listingTerm,listingTerm,listingTerm));
        model.addAttribute("reports", jdbc.queryForList("select id,reporter_email,reported_email,product_id,reason,status,created_at from user_reports order by created_at desc limit 50"));
        model.addAttribute("orders", jdbc.queryForList("select o.id,o.product_id,p.name product_name,b.name buyer_name,b.email buyer_email,s.name seller_name,s.email seller_email,o.amount,o.payment_method,o.status,o.created_at,(select m.message from chat_messages m where m.product_id=o.product_id and lower(m.sender_email)=lower(o.buyer_email) and m.message_type='PURCHASE_REQUEST' order by m.id desc limit 1) buyer_message from marketplace_orders o join products p on p.id=o.product_id join users b on lower(b.email)=lower(o.buyer_email) join users s on lower(s.email)=lower(o.seller_email) order by o.id desc limit 100"));
        model.addAttribute("audit", jdbc.queryForList("select actor_email,action,target_type,target_ref,created_at from admin_audit_log order by id desc limit 50"));
        model.addAttribute("userCount", jdbc.queryForObject("select count(*) from users", Long.class));
        model.addAttribute("listingCount", jdbc.queryForObject("select count(*) from products where is_sold=false and listing_state='PUBLISHED'", Long.class));
        model.addAttribute("openReports", jdbc.queryForObject("select count(*) from user_reports where status='OPEN'", Long.class));
        model.addAttribute("orderCount", jdbc.queryForObject("select count(*) from marketplace_orders", Long.class));
        model.addAttribute("verifiedCount",jdbc.queryForObject("select count(*) from users where student_verified=true",Long.class));
        return "admin/dashboard";
    }

    @GetMapping("/orders")
    public String orders(Authentication auth,Model model){audit(auth.getName(),"Viewed admin order audit","ADMIN","orders");model.addAttribute("orders",jdbc.queryForList("select o.id,o.product_id,p.name product_name,b.name buyer_name,b.email buyer_email,s.name seller_name,s.email seller_email,o.amount,o.payment_method,o.status,o.created_at,(select m.message from chat_messages m where m.product_id=o.product_id and lower(m.sender_email)=lower(o.buyer_email) and m.message_type='PURCHASE_REQUEST' order by m.id desc limit 1) buyer_message from marketplace_orders o join products p on p.id=o.product_id join users b on lower(b.email)=lower(o.buyer_email) join users s on lower(s.email)=lower(o.seller_email) order by o.id desc limit 100"));return "admin/orders";}

    @GetMapping("/support")
    public String support(Authentication auth,Model model){audit(auth.getName(),"Viewed private support inbox","ADMIN","support");model.addAttribute("messages",jdbc.queryForList("select m.id,m.sender_email,m.recipient_email,m.message,m.created_at,u.name sender_name from support_messages m join users u on lower(u.email)=lower(m.sender_email) where lower(m.recipient_email)=lower(?) or lower(m.sender_email)=lower(?) order by m.id desc limit 100",adminEmail,adminEmail));return "admin/support";}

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

    @PostMapping("/listings/{id}/restore")
    public String restoreListing(@PathVariable long id,Authentication auth,RedirectAttributes flash){
        int changed=jdbc.update("update products set listing_state='PUBLISHED',listing_status=case when is_sold=true then 'SOLD' else 'AVAILABLE' end,scheduled_publish_at=null,expires_at=? where id=? and is_sold=false",java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka")).plusDays(30),id);
        if(changed>0)audit(auth.getName(),"Restored listing","PRODUCT",String.valueOf(id));
        flash.addFlashAttribute("notice",changed>0?"Listing restored.":"Listing could not be restored.");return "redirect:/admin";
    }

    @PostMapping("/listings/{id}/feature")
    public String toggleFeatured(@PathVariable long id,Authentication auth,RedirectAttributes flash){
        var rows=jdbc.queryForList("select featured,name from products where id=?",id);
        if(rows.isEmpty()){flash.addFlashAttribute("notice","Listing not found.");return "redirect:/admin";}
        boolean wasFeatured=Boolean.TRUE.equals(rows.get(0).get("FEATURED"));
        jdbc.update("update products set featured=? where id=?",!wasFeatured,id);
        audit(auth.getName(),!wasFeatured?"Featured listing":"Unfeatured listing","PRODUCT",id+": "+rows.get(0).get("NAME"));
        flash.addFlashAttribute("notice",!wasFeatured?"Listing featured on discovery.":"Listing removed from featured places.");return "redirect:/admin";
    }

    @PostMapping("/users/{id}/verify")
    public String toggleVerified(@PathVariable long id,Authentication auth,RedirectAttributes flash){
        var rows=jdbc.queryForList("select email,role,student_verified from users where id=?",id);
        if(rows.isEmpty()){flash.addFlashAttribute("notice","Account not found.");return "redirect:/admin";}
        var row=rows.get(0);String email=String.valueOf(row.get("EMAIL"));
        if("ADMIN".equalsIgnoreCase(String.valueOf(row.get("ROLE")))){flash.addFlashAttribute("notice","Admin accounts do not use student verification.");return "redirect:/admin";}
        boolean verified=Boolean.TRUE.equals(row.get("STUDENT_VERIFIED"));jdbc.update("update users set student_verified=? where id=?",!verified,id);
        audit(auth.getName(),!verified?"Verified student account":"Removed student verification","USER",email);
        flash.addFlashAttribute("notice",!verified?"Student verification enabled.":"Student verification removed.");return "redirect:/admin";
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
