package com.marketplace.marketplace_web.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(nullable = false, length = 3000)
    private String description;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(name = "seller_email", nullable = false, length = 254)
    private String sellerEmail;
    @Column(name = "is_sold", nullable = false)
    private boolean sold;
    @Column(name = "view_count", nullable = false)
    private long viewCount;
    @Column(nullable = false)
    private boolean featured;
    @Column(name = "scheduled_publish_at")
    private LocalDateTime scheduledPublishAt;
    @Column(name = "buyer_email", length = 254)
    private String buyerEmail;
    @Column(name = "image_path", length = 1000)
    private String imagePath;
    @Column(name = "payment_method", length = 80)
    private String paymentMethod;
    @Column(name = "sold_at")
    private LocalDateTime soldAt;
    @Column(name = "product_condition", nullable = false, length = 40)
    private String condition = "Good";
    @Column(nullable = false)
    private boolean negotiable;
    @Column(name = "custom_attributes", length = 2000)
    private String customAttributes;
    @Column(name = "video_path", length = 1000)
    private String videoPath;
    @Column(name = "listing_state", nullable = false, length = 20)
    private String listingState = "PUBLISHED";
    @Column(name = "listing_status", nullable = false, length = 20)
    private String listingStatus = "AVAILABLE";
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "image_path", nullable = false, length = 1000)
    private List<String> images = new ArrayList<>();

    protected Product() {}
    @PrePersist void onCreate() { if (createdAt == null) createdAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSellerEmail() { return sellerEmail; }
    public void setSellerEmail(String sellerEmail) { this.sellerEmail = sellerEmail; }
    public boolean isSold() { return sold; }
    public void setSold(boolean sold) { this.sold = sold; }
    public long getViewCount() { return viewCount; }
    public void setViewCount(long viewCount) { this.viewCount = viewCount; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public LocalDateTime getScheduledPublishAt() { return scheduledPublishAt; }
    public void setScheduledPublishAt(LocalDateTime scheduledPublishAt) { this.scheduledPublishAt = scheduledPublishAt; }
    public String getBuyerEmail() { return buyerEmail; }
    public void setBuyerEmail(String buyerEmail) { this.buyerEmail = buyerEmail; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public LocalDateTime getSoldAt() { return soldAt; }
    public void setSoldAt(LocalDateTime soldAt) { this.soldAt = soldAt; }
    public String getCondition() { return condition; }
    public void setCondition(String condition) { this.condition = condition; }
    public boolean isNegotiable() { return negotiable; }
    public void setNegotiable(boolean negotiable) { this.negotiable = negotiable; }
    public String getCustomAttributes() { return customAttributes; }
    public void setCustomAttributes(String customAttributes) { this.customAttributes = customAttributes; }
    public String getVideoPath() { return videoPath; }
    public void setVideoPath(String videoPath) { this.videoPath = videoPath; }
    public String getListingState() { return listingState; }
    public void setListingState(String listingState) { this.listingState = listingState; }
    public String getListingStatus() { return listingStatus; }
    public void setListingStatus(String listingStatus) { this.listingStatus = listingStatus; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images == null ? new ArrayList<>() : new ArrayList<>(images); }
}
