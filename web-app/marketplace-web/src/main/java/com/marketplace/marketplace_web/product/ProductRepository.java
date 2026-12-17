package com.marketplace.marketplace_web.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    @Query("select p from Product p where p.listingState = 'PUBLISHED' and p.sold = false " +
            "and (p.expiresAt is null or p.expiresAt > :now) " +
            "and (:term = '' or lower(p.name) like lower(concat('%',:term,'%')) or lower(p.description) like lower(concat('%',:term,'%')) or lower(p.category) like lower(concat('%',:term,'%')) or exists (select u.id from User u where lower(u.email)=lower(p.sellerEmail) and u.searchVisible = true and u.profileVisibility <> 'PRIVATE' and (lower(u.name) like lower(concat('%',:term,'%')) or (u.showCampusPublic = true and lower(u.campus) like lower(concat('%',:term,'%')))))) " +
            "and (:category = '' or lower(p.category) = lower(:category)) " +
            "and (:status = '' or lower(p.listingStatus) = lower(:status)) " +
            "and (:minPrice is null or p.price >= :minPrice) and (:maxPrice is null or p.price <= :maxPrice) " +
            "order by case when p.featured = true then 0 else 1 end, case when :sort = 'popular' then p.viewCount end desc, case when :sort = 'price-low' then p.price end asc, case when :sort = 'price-high' then p.price end desc, p.createdAt desc")
    List<Product> browse(@Param("term") String term, @Param("category") String category,
                         @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice,
                         @Param("sort") String sort, @Param("status") String status, @Param("now") LocalDateTime now);

    List<Product> findBySellerEmailIgnoreCaseOrderByCreatedAtDesc(String sellerEmail);
    List<Product> findByBuyerEmailIgnoreCaseOrderBySoldAtDesc(String buyerEmail);
}
