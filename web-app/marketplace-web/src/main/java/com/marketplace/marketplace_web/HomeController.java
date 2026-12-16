package com.marketplace.marketplace_web;

import com.marketplace.marketplace_web.product.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {
    private final ProductService products;
    public HomeController(ProductService products) { this.products = products; }

    @GetMapping("/")
    public String home(@RequestParam(defaultValue="") String q,
                       @RequestParam(defaultValue="") String category,
                       @RequestParam(defaultValue="") String min,
                       @RequestParam(defaultValue="") String max,
                       @RequestParam(defaultValue="newest") String sort,
                       @RequestParam(defaultValue="AVAILABLE") String status, Model model) {
        model.addAttribute("products", products.browse(q, category, min, max, sort, status));
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("min", min); model.addAttribute("max", max); model.addAttribute("sort", sort); model.addAttribute("status",status);
        model.addAttribute("categories", new String[]{"Books", "Electronics", "Furniture", "Stationery", "Clothing", "Others"});
        return "home";
    }
}
