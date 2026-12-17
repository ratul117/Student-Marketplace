package com.marketplace.marketplace_web.auth;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class LoginDeviceSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final JdbcTemplate jdbc;
    public LoginDeviceSuccessHandler(JdbcTemplate jdbc){this.jdbc=jdbc;setDefaultTargetUrl("/");setAlwaysUseDefaultTargetUrl(true);}
    @Override public void onAuthenticationSuccess(HttpServletRequest request,HttpServletResponse response,Authentication auth)throws IOException,ServletException{
        String token=request.getParameter("deviceKey");
        if(token!=null&&token.length()>=20&&token.length()<=100){
            String email=auth.getName(),hash=sha256(token);
            Integer known=jdbc.queryForObject("select count(*) from user_login_devices where lower(email)=lower(?) and device_key_hash=?",Integer.class,email,hash);
            String agent=request.getHeader("User-Agent"); if(agent==null)agent="Browser"; agent=agent.substring(0,Math.min(agent.length(),170));
            if(known==null||known==0){
                jdbc.update("insert into user_login_devices(email,device_key_hash,device_label) values (?,?,?)",email,hash,agent);
                Integer alerts=jdbc.queryForObject("select case when security_alerts_enabled then 1 else 0 end from users where lower(email)=lower(?)",Integer.class,email);
                if(alerts!=null&&alerts==1)jdbc.update("insert into notifications(recipient_email,type,message) values (?,?,?)",email,"SECURITY_ALERT","A sign-in was made from a new device. If this was not you, change your password.");
            } else jdbc.update("update user_login_devices set device_label=?,last_seen=current_timestamp where lower(email)=lower(?) and device_key_hash=?",agent,email,hash);
        }
        super.onAuthenticationSuccess(request,response,auth);
    }
    private String sha256(String token){try{byte[] digest=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));StringBuilder result=new StringBuilder();for(byte b:digest)result.append(String.format("%02x",b));return result.toString();}catch(Exception e){throw new IllegalStateException(e);}}
}
