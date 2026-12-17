package com.marketplace.marketplace_web.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Controller
public class PublicProfileController {
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    public PublicProfileController(UserRepository users, JdbcTemplate jdbc) { this.users=users; this.jdbc=jdbc; }

    @GetMapping("/students/{id}")
    public String view(@PathVariable long id, Authentication auth, Model model) {
        User user=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        String visibility=jdbc.queryForObject("select profile_visibility from users where id=?",String.class,id);
        boolean signedIn=auth!=null&&auth.isAuthenticated()&&!"anonymousUser".equals(auth.getName());
        if("PRIVATE".equalsIgnoreCase(visibility)||("MEMBERS".equalsIgnoreCase(visibility)&&!signedIn))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("student",user);
        model.addAttribute("showPhoto",bool(id,"show_profile_image_public"));
        model.addAttribute("showCampus",bool(id,"show_campus_public"));
        model.addAttribute("showDepartment",bool(id,"show_department_public"));
        model.addAttribute("showYear",bool(id,"show_study_year_public"));
        model.addAttribute("showBio",bool(id,"show_bio_public"));
        model.addAttribute("products",bool(id,"show_other_listings_public")?jdbc.queryForList("select id,name,price,category,image_path from products where lower(seller_email)=lower(?) and is_sold=false and listing_state='PUBLISHED' and (expires_at is null or expires_at>current_timestamp) order by created_at desc limit 12",user.getEmail()):java.util.List.of());
        model.addAttribute("reviews",bool(id,"show_reviews_public")?jdbc.queryForList("select r.rating,r.comment,r.created_at,coalesce(nullif(u.name,''),'Student') reviewer_name from seller_reviews r join products p on p.id=r.product_id left join users u on lower(u.email)=lower(r.reviewer_email) where lower(p.seller_email)=lower(?) order by r.id desc limit 20",user.getEmail()):java.util.List.of());
        model.addAttribute("showReviews",bool(id,"show_reviews_public"));
        return "student-profile";
    }
    private boolean bool(long id,String column){Boolean value=jdbc.queryForObject("select "+column+" from users where id=?",Boolean.class,id);return Boolean.TRUE.equals(value);}
}
