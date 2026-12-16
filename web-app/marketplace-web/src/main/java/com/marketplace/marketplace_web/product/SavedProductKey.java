package com.marketplace.marketplace_web.product;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class SavedProductKey implements Serializable {
    @Column(name="user_email", length=254) private String userEmail;
    @Column(name="product_id") private Long productId;
    protected SavedProductKey() {}
    public SavedProductKey(String userEmail, Long productId) { this.userEmail=userEmail; this.productId=productId; }
    public String getUserEmail(){return userEmail;} public Long getProductId(){return productId;}
    @Override public boolean equals(Object value){if(this==value)return true;if(!(value instanceof SavedProductKey other))return false;return Objects.equals(userEmail,other.userEmail)&&Objects.equals(productId,other.productId);}
    @Override public int hashCode(){return Objects.hash(userEmail,productId);}
}
