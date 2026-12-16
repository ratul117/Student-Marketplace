package com.marketplace.marketplace_web.product;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class SavedProductService {
    private final SavedProductRepository saved;
    private final ProductRepository products;
    public SavedProductService(SavedProductRepository saved, ProductRepository products){this.saved=saved;this.products=products;}

    @Transactional
    public boolean toggle(String email, long productId){
        Product product=products.findById(productId).orElseThrow(()->new IllegalArgumentException("Listing not found."));
        if(product.getSellerEmail().equalsIgnoreCase(email)) throw new IllegalArgumentException("You cannot save your own listing.");
        SavedProductKey key=new SavedProductKey(email.toLowerCase(),productId);
        if(saved.existsById(key)){saved.deleteById(key);return false;}
        saved.save(new SavedProduct(email.toLowerCase(),productId));return true;
    }

    @Transactional(readOnly=true)
    public List<Product> getSaved(String email){
        List<Product> result=new ArrayList<>();
        for(SavedProduct item:saved.findByIdUserEmailIgnoreCaseOrderBySavedAtDesc(email))
            products.findById(item.getId().getProductId()).filter(p->!p.isSold()).ifPresent(result::add);
        return result;
    }
}
