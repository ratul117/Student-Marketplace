package com.marketplace.marketplace_web;

import com.marketplace.marketplace_web.product.ProductService;
import com.marketplace.marketplace_web.product.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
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
                       @RequestParam(defaultValue="AVAILABLE") String status, Model model) {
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
        model.addAttribute("activeChatProductIds", activeChatProductIds);
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("min", min); model.addAttribute("max", max); model.addAttribute("sort", sort); model.addAttribute("status",status);
        model.addAttribute("categories", new String[]{"Books", "Electronics", "Furniture", "Stationery", "Clothing", "Others"});
        return "home";
    }
}
