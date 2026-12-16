package com.marketplace.marketplace_web.product;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SavedProductController {
    private final SavedProductService saved;
    public SavedProductController(SavedProductService saved){this.saved=saved;}
    @GetMapping("/saved") public String page(Authentication auth, Model model){model.addAttribute("products",saved.getSaved(auth.getName()));return "saved-products";}
    @PostMapping("/products/{id}/save") public String toggle(@PathVariable long id, Authentication auth, RedirectAttributes flash){
        try{boolean added=saved.toggle(auth.getName(),id);flash.addFlashAttribute("notice",added?"Saved for later.":"Removed from saved items.");}
        catch(IllegalArgumentException e){flash.addFlashAttribute("notice",e.getMessage());}
        return "redirect:/products/"+id;
    }
}
