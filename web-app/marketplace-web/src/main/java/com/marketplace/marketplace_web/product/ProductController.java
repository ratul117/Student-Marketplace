package com.marketplace.marketplace_web.product;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.marketplace.marketplace_web.user.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import java.math.BigDecimal;

import java.util.List;

@Controller
public class ProductController {
    private final ProductService products;
    private final ProductRepository repository;
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    public ProductController(ProductService products, ProductRepository repository, UserRepository users, JdbcTemplate jdbc) { this.products=products; this.repository=repository; this.users=users; this.jdbc=jdbc; }

    @GetMapping("/products/new")
    public String newProduct(Model model) {
        model.addAttribute("productForm", new ProductForm());
        prepareNewListingForm(model);
        return "product-form";
    }

    @PostMapping("/products")
    public String create(@Valid @ModelAttribute ProductForm productForm, BindingResult result,
                         @RequestParam(name="photos", required=false) List<MultipartFile> photos,
                         @RequestParam(name="video", required=false) MultipartFile video,
                         Authentication authentication, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) { model.addAttribute("error", "Please complete all required fields correctly."); prepareNewListingForm(model); return "product-form"; }
        try {
            Product saved=products.create(authentication.getName(), productForm.getName(), productForm.getDescription(), productForm.getPrice(),
                    productForm.getCategory(), productForm.getCondition(), productForm.isNegotiable(), productForm.getCustomAttributes(),
                    productForm.getListingState(), productForm.getScheduledAt(), productForm.getExpiryDays(), photos, video);
            if("PUBLISHED".equalsIgnoreCase(saved.getListingState()))notifyWishlist(saved);
            flash.addFlashAttribute("notice", "Your listing has been saved.");
            return "redirect:/products/"+saved.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            model.addAttribute("error", ex.getMessage()); prepareNewListingForm(model); return "product-form";
        }
    }

    @GetMapping("/products/{id}")
    public String details(@PathVariable long id, Model model, Authentication authentication) {
        try {
            Product stored=repository.findById(id).orElseThrow(()->new IllegalArgumentException("Listing not found."));
            String me=authentication==null||!authentication.isAuthenticated()||authentication.getName().equals("anonymousUser")?"":authentication.getName();
            if(!me.equalsIgnoreCase(stored.getSellerEmail()))jdbc.update("update products set view_count=view_count+1 where id=?", id);
            if(!me.isBlank()&&!me.equalsIgnoreCase(stored.getSellerEmail())) {
                jdbc.update("delete from recently_viewed where lower(user_email)=lower(?) and product_id=?",me,id);
                jdbc.update("insert into recently_viewed(user_email,product_id,viewed_at) values (?,?,current_timestamp)",me,id);
            }
            boolean privateParticipant=!me.isBlank()&&(me.equalsIgnoreCase(stored.getSellerEmail())||me.equalsIgnoreCase(stored.getBuyerEmail()));
            Product product = privateParticipant ? stored : products.getPublished(id);
            model.addAttribute("product", product);
            Integer conversationCount = jdbc.queryForObject(
                    "select count(distinct case when lower(sender_email)=lower(?) then lower(recipient_email) else lower(sender_email) end) " +
                            "from chat_messages where product_id=? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?))",
                    Integer.class, product.getSellerEmail(), id, product.getSellerEmail(), product.getSellerEmail());
            model.addAttribute("conversationCount", conversationCount == null ? 0 : conversationCount);
            var seller=users.findByEmailIgnoreCase(product.getSellerEmail()).orElse(null);
            model.addAttribute("sellerName", seller==null?"Student seller":seller.getName());
            model.addAttribute("sellerId", seller==null?0L:seller.getId());
            model.addAttribute("sellerVerified", seller!=null&&seller.isStudentVerified());
            boolean sellerReviewsPublic=seller!=null&&Boolean.TRUE.equals(jdbc.queryForObject("select show_reviews_public from users where id=?",Boolean.class,seller.getId()));
            model.addAttribute("sellerReviewsPublic",sellerReviewsPublic);
            model.addAttribute("listingViews", product.getViewCount()+(me.equalsIgnoreCase(product.getSellerEmail())?0:1));
            model.addAttribute("reviews",sellerReviewsPublic?jdbc.queryForList("select coalesce(nullif(u.name,''),'Student') reviewer_name,r.rating,r.comment,r.created_at from seller_reviews r left join users u on lower(u.email)=lower(r.reviewer_email) where r.product_id=? order by r.id desc",id):List.of());
            BigDecimal average=sellerReviewsPublic?jdbc.query("select avg(rating) average_rating,count(*) review_count from seller_reviews where product_id=?",rs->{if(!rs.next()||rs.getLong("review_count")==0)return null;return rs.getBigDecimal("average_rating");},id):null;
            model.addAttribute("averageRating",average); model.addAttribute("reviewCount",sellerReviewsPublic?jdbc.queryForObject("select count(*) from seller_reviews where product_id=?",Long.class,id):0L);
            boolean eligible=!me.isBlank()&&(me.equalsIgnoreCase(product.getBuyerEmail())||jdbc.queryForObject("select count(*) from marketplace_orders where product_id=? and lower(buyer_email)=lower(?) and status in ('PAID','COMPLETED')",Integer.class,id,me)>0);
            model.addAttribute("canReview",eligible); model.addAttribute("isOwner",!me.isBlank()&&me.equalsIgnoreCase(product.getSellerEmail()));
            model.addAttribute("isAvailable",!product.isSold()&&"AVAILABLE".equalsIgnoreCase(product.getListingStatus())&&"PUBLISHED".equalsIgnoreCase(product.getListingState()));
            return "product-details";
        }
        catch (IllegalArgumentException ex) { return "redirect:/?notice=unavailable"; }
    }

    @PostMapping("/products/{id}/reviews")
    public String review(@PathVariable long id,@RequestParam int rating,@RequestParam(defaultValue="")String comment,Authentication auth,RedirectAttributes flash){
        Product product=repository.findById(id).orElse(null); if(product==null)return "redirect:/";
        String email=auth.getName();
        boolean eligible=email.equalsIgnoreCase(product.getBuyerEmail())||jdbc.queryForObject("select count(*) from marketplace_orders where product_id=? and lower(buyer_email)=lower(?) and status in ('PAID','COMPLETED')",Integer.class,id,email)>0;
        if(!eligible||email.equalsIgnoreCase(product.getSellerEmail())){flash.addFlashAttribute("notice","You can review an item only after completing a purchase.");return "redirect:/products/"+id;}
        if(rating<1||rating>5||comment.length()>600){flash.addFlashAttribute("notice","Choose a rating from 1 to 5 stars. Comments can be up to 600 characters.");return "redirect:/products/"+id;}
        try { jdbc.update("insert into seller_reviews(product_id,reviewer_email,rating,comment) values (?,?,?,?)",id,email,rating,comment.trim()); flash.addFlashAttribute("notice","Your review has been added."); }
        catch(org.springframework.dao.DuplicateKeyException ex){flash.addFlashAttribute("notice","You have already reviewed this listing.");}
        return "redirect:/products/"+id+"#reviews";
    }

    @PostMapping("/products/{id}/report")
    public String reportProduct(@PathVariable long id,@RequestParam(defaultValue="Other")String reason,@RequestParam(defaultValue="")String details,Authentication auth,RedirectAttributes flash){
        Product product=repository.findById(id).orElse(null);if(product==null)return "redirect:/";
        if(product.getSellerEmail().equalsIgnoreCase(auth.getName())){flash.addFlashAttribute("notice","You cannot report your own listing.");return "redirect:/products/"+id;}
        jdbc.update("insert into user_reports(reporter_email,reported_email,product_id,reason,details) values (?,?,?,?,?)",auth.getName(),product.getSellerEmail(),id,reason,details.substring(0,Math.min(details.length(),3000)));
        flash.addFlashAttribute("notice","Report sent to the admin.");return "redirect:/products/"+id;
    }

    @GetMapping("/my-products")
    public String mine(Authentication authentication, Model model) {
        model.addAttribute("products", products.mine(authentication.getName()));
        return "my-products";
    }

    @GetMapping("/products/{id}/edit")
    public String edit(@PathVariable long id, Authentication authentication, Model model) {
        Product product=repository.findById(id).orElseThrow();
        if (!product.getSellerEmail().equalsIgnoreCase(authentication.getName()) || product.isSold()) return "redirect:/my-products";
        ProductForm form=new ProductForm(); form.setName(product.getName()); form.setDescription(product.getDescription());
        form.setPrice(product.getPrice().toPlainString()); form.setCategory(product.getCategory()); form.setCondition(product.getCondition());
        form.setNegotiable(product.isNegotiable()); form.setCustomAttributes(product.getCustomAttributes()); form.setListingState(product.getListingState());
        form.setScheduledAt(product.getScheduledPublishAt());
        form.setExpiryDays(product.getExpiresAt()==null?30:Math.max(7,Math.min(60,(int)java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDateTime.now(),product.getExpiresAt()))));
        model.addAttribute("productForm",form); model.addAttribute("editing",true); model.addAttribute("productId",id);
        model.addAttribute("existingImages",product.getImages()); model.addAttribute("existingVideo",product.getVideoPath());
        return "product-form";
    }

    @PostMapping("/products/{id}/edit")
    public String update(@PathVariable long id, @Valid @ModelAttribute ProductForm productForm, BindingResult result,
                         @RequestParam(name="photos",required=false) List<MultipartFile> photos,
                         @RequestParam(name="removePhotos",required=false) List<String> removePhotos,
                         @RequestParam(name="video",required=false) MultipartFile video,
                         Authentication authentication, Model model, RedirectAttributes flash) {
        if (result.hasErrors()) { model.addAttribute("error","Please complete all required fields correctly."); prepareEditListingForm(model,id); return "product-form"; }
        try {
            boolean wasPublished=repository.findById(id).map(p->"PUBLISHED".equalsIgnoreCase(p.getListingState())).orElse(false);
            Product saved=products.update(id,authentication.getName(),productForm.getName(),productForm.getDescription(),productForm.getPrice(),
                    productForm.getCategory(),productForm.getCondition(),productForm.isNegotiable(),productForm.getCustomAttributes(),productForm.getListingState(),productForm.getScheduledAt(),productForm.getExpiryDays(),photos,removePhotos,video);
            if(!wasPublished&&"PUBLISHED".equalsIgnoreCase(saved.getListingState()))notifyWishlist(saved);
            flash.addFlashAttribute("notice","Listing updated."); return "redirect:/products/"+saved.getId();
        } catch (IllegalArgumentException | IllegalStateException ex) { model.addAttribute("error",ex.getMessage()); prepareEditListingForm(model,id); return "product-form"; }
    }

    private void prepareNewListingForm(Model model) {
        model.addAttribute("editing", false);
        model.addAttribute("existingImages", List.of());
        model.addAttribute("existingVideo", null);
    }

    private void prepareEditListingForm(Model model, long id) {
        Product existing = repository.findById(id).orElse(null);
        model.addAttribute("editing", true);
        model.addAttribute("productId", id);
        model.addAttribute("existingImages", existing == null ? List.of() : existing.getImages());
        model.addAttribute("existingVideo", existing == null ? null : existing.getVideoPath());
    }

    private void notifyWishlist(Product product){
        jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) " +
                        "select w.user_email,'WISHLIST_MATCH',?, ?, 'A new listing matches your wishlist alert.' from wishlist_alerts w join users u on lower(u.email)=lower(w.user_email) " +
                        "where w.is_active=true and u.product_alerts_enabled=true and lower(w.category)=lower(?) and lower(w.user_email)<>lower(?) and (w.max_price is null or w.max_price>=?)",
                product.getId(),product.getName(),product.getCategory(),product.getSellerEmail(),product.getPrice());
    }

    @PostMapping("/products/{id}/delete")
    public String delete(@PathVariable long id, Authentication authentication, RedirectAttributes flash) {
        try { products.delete(id,authentication.getName()); flash.addFlashAttribute("notice","Listing deleted."); }
        catch (IllegalArgumentException ex) { flash.addFlashAttribute("notice",ex.getMessage()); }
        return "redirect:/my-products";
    }
}
