package com.marketplace.marketplace_web.product;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class DiscoveryController {
    private static final List<String> CATEGORIES=List.of("Books","Electronics","Furniture","Stationery","Clothing","Others");
    private final JdbcTemplate jdbc;
    private final ProductRepository products;
    public DiscoveryController(JdbcTemplate jdbc,ProductRepository products){this.jdbc=jdbc;this.products=products;}

    @GetMapping("/wishlist-alerts")
    public String alerts(Authentication auth,Model model){
        model.addAttribute("alerts",jdbc.queryForList("select id,category,max_price,is_active,created_at from wishlist_alerts where lower(user_email)=lower(?) order by created_at desc",auth.getName()));
        model.addAttribute("categories",CATEGORIES);return "wishlist-alerts";
    }
    @PostMapping("/wishlist-alerts")
    public String addAlert(Authentication auth,@RequestParam String category,@RequestParam(required=false)String maxPrice,RedirectAttributes flash){
        String categoryValue=CATEGORIES.stream().filter(c->c.equalsIgnoreCase(category==null?"":category.trim())).findFirst().orElse(null);
        if(categoryValue==null){flash.addFlashAttribute("notice","Choose one of the available categories.");return "redirect:/wishlist-alerts";}
        BigDecimal cap=null;
        try{if(maxPrice!=null&&!maxPrice.isBlank()){cap=new BigDecimal(maxPrice.trim());if(cap.signum()<=0||cap.precision()>12||cap.scale()>2)throw new NumberFormatException();}}
        catch(NumberFormatException e){flash.addFlashAttribute("notice","Enter a valid maximum price, or leave it empty.");return "redirect:/wishlist-alerts";}
        Integer existing=jdbc.queryForObject("select count(*) from wishlist_alerts where lower(user_email)=lower(?) and lower(category)=lower(?)",Integer.class,auth.getName(),categoryValue);
        if(existing!=null&&existing>0)jdbc.update("update wishlist_alerts set max_price=?,is_active=true where lower(user_email)=lower(?) and lower(category)=lower(?)",cap,auth.getName(),categoryValue);
        else jdbc.update("insert into wishlist_alerts(user_email,category,max_price) values (?,?,?)",auth.getName(),categoryValue,cap);
        flash.addFlashAttribute("notice","Wishlist alert saved. We will notify you about matching new listings.");return "redirect:/wishlist-alerts";
    }
    @PostMapping("/wishlist-alerts/{id}/delete")
    public String deleteAlert(@PathVariable long id,Authentication auth,RedirectAttributes flash){jdbc.update("delete from wishlist_alerts where id=? and lower(user_email)=lower(?)",id,auth.getName());flash.addFlashAttribute("notice","Wishlist alert removed.");return "redirect:/wishlist-alerts";}

    @GetMapping("/recently-viewed")
    public String recentlyViewed(Authentication auth,Model model){
        List<Long> ids=jdbc.queryForList("select product_id from recently_viewed where lower(user_email)=lower(?) order by viewed_at desc limit 30",Long.class,auth.getName());
        Map<Long,Product> found=products.findAllById(ids).stream().collect(Collectors.toMap(Product::getId,p->p));
        model.addAttribute("products",ids.stream().map(found::get).filter(Objects::nonNull).toList());return "recently-viewed";
    }
    @PostMapping("/recently-viewed/clear")
    public String clearRecentlyViewed(Authentication auth,RedirectAttributes flash){jdbc.update("delete from recently_viewed where lower(user_email)=lower(?)",auth.getName());flash.addFlashAttribute("notice","Recently viewed history cleared.");return "redirect:/recently-viewed";}

    @PostMapping("/compare/{id}/add")
    public String addCompare(@PathVariable long id,HttpSession session,RedirectAttributes flash){
        Product product=products.findById(id).orElse(null);if(product==null){flash.addFlashAttribute("notice","Listing not found.");return "redirect:/";}
        @SuppressWarnings("unchecked") List<Long> ids=(List<Long>)session.getAttribute("compareIds");if(ids==null)ids=new ArrayList<>();
        if(!ids.contains(id)){if(ids.size()>=4){flash.addFlashAttribute("notice","Compare up to four listings at a time.");return "redirect:/products/"+id;}ids.add(id);}
        session.setAttribute("compareIds",ids);flash.addFlashAttribute("notice","Added to compare.");return "redirect:/compare";
    }
    @GetMapping("/compare")
    public String compare(HttpSession session,Model model){
        @SuppressWarnings("unchecked") List<Long> ids=(List<Long>)session.getAttribute("compareIds");if(ids==null)ids=List.of();
        Map<Long,Product> found=products.findAllById(ids).stream().collect(Collectors.toMap(Product::getId,p->p));
        model.addAttribute("products",ids.stream().map(found::get).filter(Objects::nonNull).toList());return "compare-products";
    }
    @PostMapping("/compare/{id}/remove")
    public String removeCompare(@PathVariable long id,HttpSession session){
        @SuppressWarnings("unchecked") List<Long> existing=(List<Long>)session.getAttribute("compareIds");if(existing!=null){List<Long> ids=new ArrayList<>(existing);ids.remove(id);session.setAttribute("compareIds",ids);}return "redirect:/compare";
    }
    @PostMapping("/compare/clear")
    public String clearCompare(HttpSession session){session.removeAttribute("compareIds");return "redirect:/compare";}
}
