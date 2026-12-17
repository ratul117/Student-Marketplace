package com.marketplace.marketplace_web;

import com.marketplace.marketplace_web.product.ProductService;
import com.marketplace.marketplace_web.product.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class HomeController {
    private final ProductService products;
    private final JdbcTemplate jdbc;
    public HomeController(ProductService products, JdbcTemplate jdbc) { this.products = products; this.jdbc = jdbc; }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue="") String q,
                       @RequestParam(defaultValue="") String category,
                       @RequestParam(defaultValue="") String min,
                       @RequestParam(defaultValue="") String max,
                       @RequestParam(defaultValue="newest") String sort,
                       @RequestParam(defaultValue="AVAILABLE") String status, Model model, Authentication authentication) {
        List<Product> listings = products.browse(q, category, min, max, sort, status);
        Set<Long> activeChatProductIds = new HashSet<>();
        if (!listings.isEmpty()) {
            String placeholders = String.join(",", java.util.Collections.nCopies(listings.size(), "?"));
            Object[] ids = listings.stream().map(Product::getId).toArray();
            activeChatProductIds.addAll(jdbc.queryForList(
                    "select distinct product_id from chat_messages where product_id in (" + placeholders + ")",
                    Long.class, ids));
        }
        model.addAttribute("products", listings);
        List<Product> recommendations=List.of();
        if(authentication!=null&&authentication.isAuthenticated()&&!"anonymousUser".equals(authentication.getName())) {
            String preferredCategory=jdbc.query("select p.category from recently_viewed r join products p on p.id=r.product_id where lower(r.user_email)=lower(?) order by r.viewed_at desc limit 1",rs->rs.next()?rs.getString(1):"",authentication.getName());
            List<Product> candidates=products.browse("",preferredCategory,"","","popular","AVAILABLE");
            recommendations=candidates.stream().filter(p->!p.getSellerEmail().equalsIgnoreCase(authentication.getName())).limit(4).toList();
            if(recommendations.isEmpty())recommendations=products.browse("","","","","popular","AVAILABLE").stream().filter(p->!p.getSellerEmail().equalsIgnoreCase(authentication.getName())).limit(4).toList();
        }
        List<Product> popular=products.browse("","","","","popular","AVAILABLE").stream()
                .filter(p->authentication==null||!authentication.isAuthenticated()||"anonymousUser".equals(authentication.getName())||!p.getSellerEmail().equalsIgnoreCase(authentication.getName()))
                .limit(4).toList();
        List<Product> discoveryPicks=recommendations.isEmpty()?popular:recommendations;
        model.addAttribute("discoveryPicks",discoveryPicks);
        model.addAttribute("personalizedPicks",!recommendations.isEmpty());
        model.addAttribute("hasFilters",!q.isBlank()||!category.isBlank()||!min.isBlank()||!max.isBlank()||!"AVAILABLE".equals(status)||!"newest".equals(sort));
        model.addAttribute("activeChatProductIds", activeChatProductIds);
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("min", min); model.addAttribute("max", max); model.addAttribute("sort", sort); model.addAttribute("status",status);
        model.addAttribute("categories", new String[]{"Books", "Electronics", "Furniture", "Stationery", "Clothing", "Others"});
        return "home";
    }

}
