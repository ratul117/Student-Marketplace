package com.marketplace.marketplace_web.product;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Component
public class ScheduledListingPublisher {
    private final JdbcTemplate jdbc;
    public ScheduledListingPublisher(JdbcTemplate jdbc){this.jdbc=jdbc;}

    @Scheduled(fixedDelay=60_000,initialDelay=15_000)
    public void publishDueListings(){
        LocalDateTime now=LocalDateTime.now(ZoneId.of("Asia/Dhaka"));
        List<Map<String,Object>> due=jdbc.queryForList("select id,name,category,seller_email,price from products where listing_state='SCHEDULED' and scheduled_publish_at<=?",now);
        for(Map<String,Object> listing:due){
            long id=((Number)listing.get("ID")).longValue();
            int published=jdbc.update("update products set listing_state='PUBLISHED',scheduled_publish_at=null where id=? and listing_state='SCHEDULED' and scheduled_publish_at<=?",id,now);
            if(published>0)jdbc.update("insert into notifications(recipient_email,type,product_id,product_name,message) select user_email,'WISHLIST_MATCH',?,?,'A new listing matches your wishlist alert.' from wishlist_alerts where is_active=true and lower(category)=lower(?) and lower(user_email)<>lower(?) and (max_price is null or max_price>=?)",
                    id,listing.get("NAME"),listing.get("CATEGORY"),listing.get("SELLER_EMAIL"),listing.get("PRICE"));
        }
    }
}
