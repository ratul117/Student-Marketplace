package com.marketplace.marketplace_web.product;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SavedProductRepository extends JpaRepository<SavedProduct, SavedProductKey> {
    List<SavedProduct> findByIdUserEmailIgnoreCaseOrderBySavedAtDesc(String userEmail);
}
