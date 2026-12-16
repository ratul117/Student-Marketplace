package com.marketplace.marketplace_web.product;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="saved_products")
public class SavedProduct {
    @EmbeddedId private SavedProductKey id;
    @Column(name="saved_at", nullable=false) private LocalDateTime savedAt;
    protected SavedProduct(){}
    public SavedProduct(String email, Long productId){id=new SavedProductKey(email,productId);savedAt=LocalDateTime.now();}
    public SavedProductKey getId(){return id;} public LocalDateTime getSavedAt(){return savedAt;}
}
