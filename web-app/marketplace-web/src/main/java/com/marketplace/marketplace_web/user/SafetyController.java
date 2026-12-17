package com.marketplace.marketplace_web.user;

import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.transaction.annotation.Transactional;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalTime;
import java.util.*;

@Controller
public class SafetyController {
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final SessionRegistry sessions;
    private final ObjectMapper json = new ObjectMapper();
    public SafetyController(JdbcTemplate jdbc, PasswordEncoder passwords, SessionRegistry sessions) { this.jdbc=jdbc; this.passwords=passwords; this.sessions=sessions; }

    @GetMapping("/privacy-safety")
    public String page(Authentication auth, HttpServletRequest request, Model model) {
        String me=auth.getName();
        model.addAttribute("settings", jdbc.queryForMap("select profile_visibility,search_visible,show_profile_image_public,show_campus_public,show_department_public,show_study_year_public,show_bio_public,show_other_listings_public,show_reviews_public,show_online_status,share_read_receipts,message_notifications_enabled,product_alerts_enabled,security_alerts_enabled,quiet_hours_enabled,quiet_hours_start,quiet_hours_end,chat_retention_days from users where lower(email)=lower(?)",me));
        model.addAttribute("blocks",jdbc.queryForList("select b.blocked_email,u.name,b.created_at from user_blocks b left join users u on lower(u.email)=lower(b.blocked_email) where lower(b.blocker_email)=lower(?) order by b.created_at desc",me));
        model.addAttribute("reports",jdbc.queryForList("select reason,status,created_at from user_reports where lower(reporter_email)=lower(?) order by id desc limit 50",me));
        model.addAttribute("devices",jdbc.queryForList("select device_label,first_seen,last_seen from user_login_devices where lower(email)=lower(?) order by last_seen desc limit 20",me));
        java.util.List<Map<String,Object>> sessionRows=new java.util.ArrayList<>();
        Object principal=auth==null?null:auth.getPrincipal();
        for(SessionInformation session:principal==null?List.<SessionInformation>of():sessions.getAllSessions(principal,false)){
            Map<String,Object> item=new LinkedHashMap<>();item.put("id",session.getSessionId());item.put("lastRequest",session.getLastRequest());item.put("current",session.getSessionId().equals(request.getSession().getId()));sessionRows.add(item);
        }
        model.addAttribute("sessions",sessionRows);
        model.addAttribute("activityCount",jdbc.queryForObject("select count(*) from recently_viewed where lower(user_email)=lower(?)",Integer.class,me));
        Integer passwordChanges=jdbc.queryForObject("select count(*) from account_activity where lower(email)=lower(?) and event='Password changed'",Integer.class,me);
        model.addAttribute("passwordUpdated",passwordChanges!=null&&passwordChanges>0);
        String role=jdbc.queryForObject("select role from users where lower(email)=lower(?)",String.class,me);
        model.addAttribute("isAdmin","ADMIN".equalsIgnoreCase(role));
        return "privacy-safety";
    }

    @PostMapping("/privacy-safety/settings")
    public String save(@RequestParam(defaultValue="PUBLIC") String profileVisibility,
                       @RequestParam(defaultValue="false") boolean searchVisible,
                       @RequestParam(defaultValue="false") boolean showProfileImagePublic,
                       @RequestParam(defaultValue="false") boolean showCampusPublic,
                       @RequestParam(defaultValue="false") boolean showDepartmentPublic,
                       @RequestParam(defaultValue="false") boolean showStudyYearPublic,
                       @RequestParam(defaultValue="false") boolean showBioPublic,
                       @RequestParam(defaultValue="false") boolean showOtherListingsPublic,
                       @RequestParam(defaultValue="false") boolean showReviewsPublic,
                       @RequestParam(defaultValue="false") boolean showOnlineStatus,
                       @RequestParam(defaultValue="false") boolean shareReadReceipts,
                       @RequestParam(defaultValue="false") boolean messageNotificationsEnabled,
                       @RequestParam(defaultValue="false") boolean productAlertsEnabled,
                       @RequestParam(defaultValue="false") boolean securityAlertsEnabled,
                       @RequestParam(defaultValue="false") boolean quietHoursEnabled,
                       @RequestParam(defaultValue="22:00") String quietHoursStart,
                       @RequestParam(defaultValue="07:00") String quietHoursEnd,
                       @RequestParam(defaultValue="0") int chatRetentionDays,
                       Authentication auth, RedirectAttributes flash) {
        String visibility=profileVisibility.toUpperCase(Locale.ROOT);
        if(!Set.of("PUBLIC","MEMBERS","PRIVATE").contains(visibility) || !Set.of(0,30,90,180,365).contains(chatRetentionDays)) {
            flash.addFlashAttribute("notice","Choose a valid visibility and message-retention option."); return "redirect:/privacy-safety";
        }
        LocalTime start,end;
        try { start=LocalTime.parse(quietHoursStart); end=LocalTime.parse(quietHoursEnd); }
        catch(Exception e){flash.addFlashAttribute("notice","Enter valid quiet-hour times."); return "redirect:/privacy-safety";}
        jdbc.update("update users set profile_visibility=?,search_visible=?,show_profile_image_public=?,show_campus_public=?,show_department_public=?,show_study_year_public=?,show_bio_public=?,show_other_listings_public=?,show_reviews_public=?,show_online_status=?,share_read_receipts=?,message_notifications_enabled=?,product_alerts_enabled=?,security_alerts_enabled=?,quiet_hours_enabled=?,quiet_hours_start=?,quiet_hours_end=?,chat_retention_days=? where lower(email)=lower(?)",
                visibility,searchVisible,showProfileImagePublic,showCampusPublic,showDepartmentPublic,showStudyYearPublic,showBioPublic,showOtherListingsPublic,showReviewsPublic,showOnlineStatus,shareReadReceipts,messageNotificationsEnabled,productAlertsEnabled,securityAlertsEnabled,quietHoursEnabled,start,end,chatRetentionDays,auth.getName());
        jdbc.update("insert into account_activity(email,event) values (?,?)",auth.getName(),"Privacy settings updated");
        flash.addFlashAttribute("notice","Privacy settings saved."); return "redirect:/privacy-safety";
    }

    @PostMapping("/privacy-safety/unblock")
    public String unblock(@RequestParam String email,Authentication auth,RedirectAttributes flash){jdbc.update("delete from user_blocks where lower(blocker_email)=lower(?) and lower(blocked_email)=lower(?)",auth.getName(),email);flash.addFlashAttribute("notice","User unblocked.");return "redirect:/privacy-safety";}

    @PostMapping("/privacy-safety/activity/clear")
    public String clearActivity(Authentication auth,RedirectAttributes flash){jdbc.update("delete from recently_viewed where lower(user_email)=lower(?)",auth.getName());flash.addFlashAttribute("notice","Recently viewed history cleared.");return "redirect:/privacy-safety";}

    @PostMapping("/account/sessions/{sessionId}/revoke")
    public String revokeSession(@PathVariable String sessionId,Authentication auth,HttpServletRequest request,RedirectAttributes flash){
        if(sessionId.equals(request.getSession().getId())){flash.addFlashAttribute("notice","Use Sign out to end your current session.");return "redirect:/privacy-safety";}
        Object principal=auth==null?null:auth.getPrincipal();
        for(SessionInformation session:principal==null?List.<SessionInformation>of():sessions.getAllSessions(principal,false))if(session.getSessionId().equals(sessionId)){session.expireNow();flash.addFlashAttribute("notice","That sign-in session has been ended.");return "redirect:/privacy-safety";}
        flash.addFlashAttribute("notice","Session was not found or is already closed.");return "redirect:/privacy-safety";
    }

    @GetMapping("/account/data-export")
    public ResponseEntity<byte[]> export(Authentication auth) throws Exception {
        String me=auth.getName(); Map<String,Object> bundle=new LinkedHashMap<>();
        bundle.put("exportedAt",java.time.Instant.now().toString());
        bundle.put("profile",jdbc.queryForMap("select id,name,email,student_id,phone,campus,department,study_year,location,bio,profile_image from users where lower(email)=lower(?)",me));
        bundle.put("listings",jdbc.queryForList("select id,name,description,price,category,listing_status,listing_state,created_at,expires_at from products where lower(seller_email)=lower(?) order by id",me));
        bundle.put("orders",jdbc.queryForList("select o.id,o.product_id,p.name product_name,case when lower(o.buyer_email)=lower(?) then 'BUYER' else 'SELLER' end myRole,o.amount,o.status,o.payment_method,o.created_at,o.paid_at from marketplace_orders o join products p on p.id=o.product_id where lower(o.buyer_email)=lower(?) or lower(o.seller_email)=lower(?) order by o.id",me,me,me));
        bundle.put("reviews",jdbc.queryForList("select product_id,rating,comment,created_at from seller_reviews where lower(reviewer_email)=lower(?)",me));
        bundle.put("reviewsReceived",jdbc.queryForList("select r.product_id,r.rating,r.comment,r.created_at from seller_reviews r join products p on p.id=r.product_id where lower(p.seller_email)=lower(?)",me));
        bundle.put("messages",jdbc.queryForList("select product_id,case when lower(sender_email)=lower(?) then 'SENT' else 'RECEIVED' end direction,message,message_type,created_at from chat_messages where lower(sender_email)=lower(?) or lower(recipient_email)=lower(?) order by id",me,me,me));
        bundle.put("supportMessages",jdbc.queryForList("select case when lower(sender_email)=lower(?) then 'SENT' else 'RECEIVED' end direction,message,created_at from support_messages where lower(sender_email)=lower(?) or lower(recipient_email)=lower(?) order by id",me,me,me));
        bundle.put("notifications",jdbc.queryForList("select type,product_id,product_name,message,created_at,is_read from notifications where lower(recipient_email)=lower(?) order by id",me));
        bundle.put("reports",jdbc.queryForList("select product_id,reason,details,status,created_at from user_reports where lower(reporter_email)=lower(?)",me));
        bundle.put("recentlyViewed",jdbc.queryForList("select product_id,viewed_at from recently_viewed where lower(user_email)=lower(?) order by viewed_at desc",me));
        bundle.put("savedListings",jdbc.queryForList("select product_id,saved_at from saved_products where lower(user_email)=lower(?) order by saved_at desc",me));
        bundle.put("wishlistAlerts",jdbc.queryForList("select category,max_price,is_active,created_at from wishlist_alerts where lower(user_email)=lower(?) order by id",me));
        bundle.put("blockedAccounts",jdbc.queryForList("select coalesce(nullif(u.name,''),'Student') blocked_person,b.created_at from user_blocks b left join users u on lower(u.email)=lower(b.blocked_email) where lower(b.blocker_email)=lower(?)",me));
        bundle.put("signInDevices",jdbc.queryForList("select device_label,first_seen,last_seen from user_login_devices where lower(email)=lower(?) order by last_seen desc",me));
        bundle.put("accountActivity",jdbc.queryForList("select event,created_at from account_activity where lower(email)=lower(?) order by id desc",me));
        byte[] body=json.writerWithDefaultPrettyPrinter().writeValueAsBytes(bundle);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=student-marketplace-data.json").contentType(MediaType.APPLICATION_JSON).body(body);
    }

    @PostMapping("/account/change-password")
    public String changePassword(@RequestParam String currentPassword,@RequestParam String newPassword,@RequestParam String confirmPassword,Authentication auth,RedirectAttributes flash){
        String storedHash=jdbc.queryForObject("select password from users where lower(email)=lower(?)",String.class,auth.getName());
        if(storedHash==null||!passwords.matches(currentPassword,storedHash)){flash.addFlashAttribute("notice","Current password did not match.");return "redirect:/privacy-safety#password";}
        if(newPassword.length()<6||newPassword.length()>128||!newPassword.equals(confirmPassword)){flash.addFlashAttribute("notice","Use a matching password with at least 6 characters.");return "redirect:/privacy-safety#password";}
        jdbc.update("update users set password=? where lower(email)=lower(?)",passwords.encode(newPassword),auth.getName());
        jdbc.update("insert into account_activity(email,event) values (?,?)",auth.getName(),"Password changed");
        Integer alerts=jdbc.queryForObject("select case when security_alerts_enabled then 1 else 0 end from users where lower(email)=lower(?)",Integer.class,auth.getName());
        if(alerts!=null&&alerts==1)jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",auth.getName(),"SECURITY_ALERT","Your account password was changed.");
        flash.addFlashAttribute("notice","Password updated.");return "redirect:/privacy-safety#password";
    }

    @PostMapping("/account/delete")
    @Transactional
    public String deleteAccount(@RequestParam String currentPassword,@RequestParam String confirmation,Authentication auth,HttpServletRequest request,HttpServletResponse response,RedirectAttributes flash){
        String email=auth.getName(); Map<String,Object> user=jdbc.queryForMap("select password,role from users where lower(email)=lower(?)",email);
        if("ADMIN".equalsIgnoreCase(String.valueOf(user.get("ROLE")))){flash.addFlashAttribute("notice","Admin accounts cannot be closed from this page.");return "redirect:/privacy-safety#account";}
        if(!"DELETE".equals(confirmation)||!passwords.matches(currentPassword,String.valueOf(user.get("PASSWORD")))){flash.addFlashAttribute("notice","Enter DELETE and your current password to close the account.");return "redirect:/privacy-safety#account";}
        String suffix=UUID.randomUUID().toString().replace("-","");String anonymizedEmail="deleted-"+suffix+"@deleted.invalid";String anonymizedId="DELETED-"+suffix;
        jdbc.update("insert into users(name,student_id,email,password,role,is_disabled,student_verified) values (?,?,?,?,?,?,?)","Deleted student",anonymizedId,anonymizedEmail,passwords.encode(UUID.randomUUID().toString()),"STUDENT",true,false);
        jdbc.update("delete from product_images where product_id in (select id from products where lower(seller_email)=lower(?))",email);
        jdbc.update("update products set seller_email=case when lower(seller_email)=lower(?) then ? else seller_email end,buyer_email=case when lower(buyer_email)=lower(?) then ? else buyer_email end,listing_state=case when lower(seller_email)=lower(?) then 'REMOVED' else listing_state end,listing_status=case when lower(seller_email)=lower(?) then 'REMOVED' else listing_status end,name=case when lower(seller_email)=lower(?) then 'Removed listing' else name end,description=case when lower(seller_email)=lower(?) then 'This listing is no longer available.' else description end,image_path=case when lower(seller_email)=lower(?) then null else image_path end,video_path=case when lower(seller_email)=lower(?) then null else video_path end where lower(seller_email)=lower(?) or lower(buyer_email)=lower(?)",email,anonymizedEmail,email,anonymizedEmail,email,email,email,email,email,email,email,email);
        jdbc.update("update marketplace_orders set buyer_email=case when lower(buyer_email)=lower(?) then ? else buyer_email end,seller_email=case when lower(seller_email)=lower(?) then ? else seller_email end where lower(buyer_email)=lower(?) or lower(seller_email)=lower(?)",email,anonymizedEmail,email,anonymizedEmail,email,email);
        jdbc.update("delete from users where lower(email)=lower(?)",email);
        new SecurityContextLogoutHandler().logout(request,response,auth);
        return "redirect:/?accountClosed";
    }
}
