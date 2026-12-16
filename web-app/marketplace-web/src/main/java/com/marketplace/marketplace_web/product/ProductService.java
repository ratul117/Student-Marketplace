package com.marketplace.marketplace_web.product;

import com.marketplace.marketplace_web.user.User;
import com.marketplace.marketplace_web.user.UserRepository;
import com.marketplace.marketplace_web.media.CloudinaryStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductRepository products;
    private final UserRepository users;
    private final Path uploadDirectory;
    private final CloudinaryStorageService cloudinaryStorage;

    public ProductService(ProductRepository products, UserRepository users,
                          CloudinaryStorageService cloudinaryStorage,
                          @Value("${marketplace.uploads-dir:./data/uploads}") String uploadsDir) {
        this.products = products;
        this.users = users;
        this.cloudinaryStorage = cloudinaryStorage;
        this.uploadDirectory = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<Product> browse(String term, String category, String minPrice, String maxPrice, String sort, String status) {
        BigDecimal min = parseFilterPrice(minPrice), max = parseFilterPrice(maxPrice);
        if (min != null && max != null && min.compareTo(max) > 0) { BigDecimal swap = min; min = max; max = swap; }
        String order = List.of("newest", "popular", "price-low", "price-high").contains(sort) ? sort : "newest";
        String visibleStatus=List.of("AVAILABLE","RESERVED").contains(status==null?"":status.toUpperCase(Locale.ROOT))?status.toUpperCase(Locale.ROOT):"AVAILABLE";
        return products.browse(term == null ? "" : term.trim(), category == null ? "" : category.trim(), min, max, order, visibleStatus, java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka")));
    }

    private BigDecimal parseFilterPrice(String value) {
        if (value == null || value.isBlank()) return null;
        try { BigDecimal price = new BigDecimal(value.trim()); return price.signum() < 0 ? null : price; }
        catch (NumberFormatException ignored) { return null; }
    }

    @Transactional(readOnly = true)
    public Product getPublished(long id) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Listing not found."));
        if (!"PUBLISHED".equalsIgnoreCase(product.getListingState()) || product.isSold()
                || product.getExpiresAt() != null && product.getExpiresAt().isBefore(java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka")))) {
            throw new IllegalArgumentException("This listing is no longer available.");
        }
        return product;
    }

    @Transactional(readOnly = true)
    public List<Product> mine(String email) { return products.findBySellerEmailIgnoreCaseOrderByCreatedAtDesc(email); }

    @Transactional
    public Product create(String email, String name, String description, String rawPrice, String category,
                          String condition, boolean negotiable, String customAttributes, String listingState,
                          java.time.LocalDateTime scheduledAt, int expiryDays, List<MultipartFile> photos, MultipartFile video) {
        User seller = users.findByEmailIgnoreCase(email).orElseThrow();
        Product product = new Product();
        fill(product, name, description, rawPrice, category, condition, negotiable, customAttributes, listingState, scheduledAt, expiryDays);
        product.setSellerEmail(seller.getEmail());
        List<String> paths = saveImages(photos);
        product.setImages(paths);
        product.setImagePath(paths.isEmpty() ? null : paths.get(0));
        if(video!=null&&!video.isEmpty()) product.setVideoPath(saveVideo(video));
        product.setScheduledPublishAt("SCHEDULED".equals(product.getListingState()) ? scheduledAt : null);
        product.setExpiresAt("DRAFT".equals(product.getListingState()) ? null : ("SCHEDULED".equals(product.getListingState()) ? scheduledAt : java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka"))).plusDays(expiryDays));
        return products.save(product);
    }

    @Transactional
    public Product update(long id, String email, String name, String description, String rawPrice, String category,
                          String condition, boolean negotiable, String customAttributes, String listingState,
                          java.time.LocalDateTime scheduledAt, int expiryDays, List<MultipartFile> newPhotos, List<String> removeExistingPhotos, MultipartFile video) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Listing not found."));
        if (!product.getSellerEmail().equalsIgnoreCase(email) || product.isSold()) throw new IllegalArgumentException("You are not allowed to edit this listing.");
        fill(product, name, description, rawPrice, category, condition, negotiable, customAttributes, listingState, scheduledAt, expiryDays);
        List<String> paths = new ArrayList<>(product.getImages());
        paths.removeAll(removeExistingPhotos == null ? List.of() : removeExistingPhotos);
        paths.addAll(saveImages(newPhotos));
        if (paths.size() > 6) throw new IllegalArgumentException("You can add up to 6 photos.");
        product.setImages(paths);
        product.setImagePath(paths.isEmpty() ? null : paths.get(0));
        if(video!=null&&!video.isEmpty()) product.setVideoPath(saveVideo(video));
        product.setScheduledPublishAt("SCHEDULED".equals(product.getListingState()) ? scheduledAt : null);
        product.setExpiresAt("DRAFT".equals(product.getListingState()) ? null : ("SCHEDULED".equals(product.getListingState()) ? scheduledAt : java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka"))).plusDays(expiryDays));
        return products.save(product);
    }

    @Transactional
    public void delete(long id, String email) {
        Product product = products.findById(id).orElseThrow(() -> new IllegalArgumentException("Listing not found."));
        if (!product.getSellerEmail().equalsIgnoreCase(email) || product.isSold()) throw new IllegalArgumentException("You are not allowed to delete this listing.");
        products.delete(product);
    }

    private void fill(Product product, String name, String description, String rawPrice, String category,
                      String condition, boolean negotiable, String customAttributes, String state, java.time.LocalDateTime scheduledAt, int expiryDays) {
        String cleanName = name == null ? "" : name.trim();
        String cleanDescription = description == null ? "" : description.trim();
        String cleanCategory = category == null ? "" : category.trim();
        if (cleanName.isEmpty() || cleanName.length() > 120) throw new IllegalArgumentException("Product name must be between 1 and 120 characters.");
        if (cleanDescription.isEmpty() || cleanDescription.length() > 3000) throw new IllegalArgumentException("Description must be between 1 and 3,000 characters.");
        if (cleanCategory.isEmpty() || cleanCategory.length() > 80) throw new IllegalArgumentException("Choose a category.");
        BigDecimal price;
        try { price = new BigDecimal(rawPrice.trim()); } catch (Exception e) { throw new IllegalArgumentException("Enter a valid price."); }
        if (price.signum() <= 0 || price.scale() > 2 || price.precision() > 12) throw new IllegalArgumentException("Price must be greater than 0 and can have up to 2 decimal places.");
        List<String> allowed = List.of("New", "Like New", "Good", "Used");
        String cleanCondition = allowed.stream().filter(s -> s.equalsIgnoreCase(condition == null ? "" : condition.trim())).findFirst().orElse("Good");
        String cleanState = List.of("DRAFT","SCHEDULED").stream().anyMatch(s->s.equalsIgnoreCase(state==null?"":state.trim())) ? state.trim().toUpperCase(Locale.ROOT) : "PUBLISHED";
        if(!List.of(7,14,30,60).contains(expiryDays)) throw new IllegalArgumentException("Choose a listing duration.");
        java.time.LocalDateTime nowDhaka=java.time.LocalDateTime.now(java.time.ZoneId.of("Asia/Dhaka"));
        if("SCHEDULED".equals(cleanState)&&(scheduledAt==null||!scheduledAt.isAfter(nowDhaka)||scheduledAt.isAfter(nowDhaka.plusDays(30))))throw new IllegalArgumentException("Choose a publish time within the next 30 days.");
        product.setName(cleanName); product.setDescription(cleanDescription); product.setPrice(price);
        product.setCategory(cleanCategory); product.setCondition(cleanCondition); product.setNegotiable(negotiable);
        product.setCustomAttributes(customAttributes == null ? "" : customAttributes.trim());
        product.setListingState(cleanState);
    }

    private List<String> saveImages(List<MultipartFile> files) {
        if (files == null) return List.of();
        List<String> saved = new ArrayList<>();
        try {
            Files.createDirectories(uploadDirectory);
            for (MultipartFile file : files) {
                if (file == null || file.isEmpty()) continue;
                if (saved.size() >= 6) throw new IllegalArgumentException("You can add up to 6 photos.");
                String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
                if (!List.of("image/jpeg", "image/png", "image/webp").contains(type) || file.getSize() > 8 * 1024 * 1024) {
                    throw new IllegalArgumentException("Choose JPG, PNG, or WEBP photos under 8 MB each.");
                }
                String extension = type.equals("image/png") ? ".png" : type.equals("image/webp") ? ".webp" : ".jpg";
                if (cloudinaryStorage.isConfigured()) {
                    saved.add(cloudinaryStorage.upload(file, "student-marketplace/products", "image"));
                } else {
                    Files.createDirectories(uploadDirectory);
                    String filename = UUID.randomUUID() + extension;
                    Path target = uploadDirectory.resolve(filename).normalize();
                    if (!target.startsWith(uploadDirectory)) throw new IllegalArgumentException("Invalid upload path.");
                    file.transferTo(target);
                    saved.add("/uploads/" + filename);
                }
            }
        } catch (IOException e) { throw new IllegalStateException("Could not save the photo.", e); }
        return saved;
    }

    private String saveVideo(MultipartFile file) {
        String type=file.getContentType()==null?"":file.getContentType().toLowerCase(Locale.ROOT);
        if(!List.of("video/mp4","video/webm","video/quicktime").contains(type)||file.getSize()>30*1024*1024) throw new IllegalArgumentException("Choose an MP4, WEBM, or MOV video under 30 MB.");
        String extension=type.equals("video/webm")?".webm":type.equals("video/quicktime")?".mov":".mp4";
        String filename=UUID.randomUUID()+extension;
        if (cloudinaryStorage.isConfigured()) return cloudinaryStorage.upload(file, "student-marketplace/videos", "video");
        try { Files.createDirectories(uploadDirectory); Path target=uploadDirectory.resolve(filename).normalize(); if(!target.startsWith(uploadDirectory))throw new IllegalArgumentException("Invalid video path."); file.transferTo(target); return "/uploads/"+filename; }
        catch(IOException ex){throw new IllegalStateException("Could not save the video.",ex);}
    }
}

