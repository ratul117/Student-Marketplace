package com.marketplace.marketplace_web.user;

import com.marketplace.marketplace_web.media.CloudinaryStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Controller
public class ProfileController {
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final Path uploadDirectory;
    private final CloudinaryStorageService cloudinaryStorage;
    public ProfileController(UserRepository users, JdbcTemplate jdbc, CloudinaryStorageService cloudinaryStorage,
                             @Value("${marketplace.uploads-dir:./data/uploads}") String uploads) {
        this.users=users; this.jdbc=jdbc; this.cloudinaryStorage=cloudinaryStorage; this.uploadDirectory=Paths.get(uploads).toAbsolutePath().normalize();
    }

    @GetMapping("/profile")
    public String profile(Authentication auth, Model model) {
        model.addAttribute("profile", users.findByEmailIgnoreCase(auth.getName()).orElseThrow());
        return "profile";
    }

    @PostMapping("/profile")
    public String update(Authentication auth, @RequestParam String name, @RequestParam(required=false) String phone,
                         @RequestParam(required=false) String campus, @RequestParam(required=false) String department,
                         @RequestParam(required=false) String studyYear, @RequestParam(required=false) String location,
                         @RequestParam(required=false) String bio, @RequestParam(defaultValue="false") boolean showOnlineStatus,
                         @RequestParam(required=false) MultipartFile photo, RedirectAttributes flash) {
        String cleanName=clean(name,80), cleanPhone=clean(phone,30), cleanCampus=clean(campus,100), cleanDepartment=clean(department,100),
                cleanYear=clean(studyYear,40), cleanLocation=clean(location,120), cleanBio=clean(bio,500);
        if (cleanName.isBlank()) { flash.addFlashAttribute("notice","Enter your name."); return "redirect:/profile"; }
        String email=auth.getName();
        User user=users.findByEmailIgnoreCase(email).orElseThrow();
        String image=user.getProfileImage();
        try {
            if (photo!=null && !photo.isEmpty()) {
                String type=photo.getContentType()==null?"":photo.getContentType().toLowerCase(Locale.ROOT);
                if (!List.of("image/jpeg","image/png","image/webp").contains(type)||photo.getSize()>5*1024*1024) throw new IllegalArgumentException("Choose a JPG, PNG, or WEBP image under 5 MB.");
                if (cloudinaryStorage.isConfigured()) {
                    image=cloudinaryStorage.upload(photo,"student-marketplace/profiles","image");
                } else {
                    Files.createDirectories(uploadDirectory);
                    String extension=type.equals("image/png")?".png":type.equals("image/webp")?".webp":".jpg";
                    String filename=UUID.randomUUID()+extension;
                    Path destination=uploadDirectory.resolve(filename).normalize();
                    if(!destination.startsWith(uploadDirectory)) throw new IllegalArgumentException("Invalid image path.");
                    photo.transferTo(destination); image="/uploads/"+filename;
                }
            }
        } catch(Exception ex) {
            flash.addFlashAttribute("notice",ex instanceof IllegalArgumentException?ex.getMessage():"Could not save the profile photo.");
            return "redirect:/profile";
        }
        jdbc.update("update users set name=?,phone=?,campus=?,department=?,study_year=?,location=?,bio=?,profile_image=?,show_online_status=? where lower(email)=lower(?)",
                cleanName,cleanPhone,cleanCampus,cleanDepartment,cleanYear,cleanLocation,cleanBio,image,showOnlineStatus,email);
        jdbc.update("insert into account_activity(email,event) values (?,?)",email,"Profile updated");
        flash.addFlashAttribute("notice","Profile updated.");
        return "redirect:/profile";
    }
    private String clean(String value,int max){String v=value==null?"":value.trim();return v.length()>max?v.substring(0,max):v;}
}
