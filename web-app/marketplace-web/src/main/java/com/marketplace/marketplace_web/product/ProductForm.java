package com.marketplace.marketplace_web.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

public class ProductForm {
    @NotBlank @Size(max = 120) private String name;
    @NotBlank @Size(max = 3000) private String description;
    @NotBlank private String price;
    @NotBlank @Size(max = 80) private String category;
    private String condition = "Good";
    private boolean negotiable;
    @Size(max = 2000) private String customAttributes;
    private String listingState = "PUBLISHED";
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime scheduledAt;
    private int expiryDays = 30;
    public String getName(){return name;} public void setName(String value){name=value;}
    public String getDescription(){return description;} public void setDescription(String value){description=value;}
    public String getPrice(){return price;} public void setPrice(String value){price=value;}
    public String getCategory(){return category;} public void setCategory(String value){category=value;}
    public String getCondition(){return condition;} public void setCondition(String value){condition=value;}
    public boolean isNegotiable(){return negotiable;} public void setNegotiable(boolean value){negotiable=value;}
    public String getCustomAttributes(){return customAttributes;} public void setCustomAttributes(String value){customAttributes=value;}
    public String getListingState(){return listingState;} public void setListingState(String value){listingState=value;}
    public LocalDateTime getScheduledAt(){return scheduledAt;} public void setScheduledAt(LocalDateTime value){scheduledAt=value;}
    public int getExpiryDays(){return expiryDays;} public void setExpiryDays(int value){expiryDays=value;}
}
