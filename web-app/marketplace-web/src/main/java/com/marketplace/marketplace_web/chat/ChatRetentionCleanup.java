package com.marketplace.marketplace_web.chat;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class ChatRetentionCleanup {
    private final JdbcTemplate jdbc;
    public ChatRetentionCleanup(JdbcTemplate jdbc){this.jdbc=jdbc;}

    // A cleanup window is evaluated daily. A participant's retention preference expires
    // messages on either side of that participant's conversations.
    @Scheduled(cron="0 15 3 * * *", zone="Asia/Dhaka")
    public void removeExpiredMessages(){
        List<Map<String,Object>> choices=jdbc.queryForList("select email,chat_retention_days from users where chat_retention_days>0");
        for(Map<String,Object> choice:choices){
            String email=String.valueOf(choice.get("EMAIL"));
            int days=((Number)choice.get("CHAT_RETENTION_DAYS")).intValue();
            LocalDateTime cutoff=LocalDateTime.now().minusDays(days);
            jdbc.update("delete from chat_messages where created_at<? and (lower(sender_email)=lower(?) or lower(recipient_email)=lower(?))",cutoff,email,email);
        }
    }
}
