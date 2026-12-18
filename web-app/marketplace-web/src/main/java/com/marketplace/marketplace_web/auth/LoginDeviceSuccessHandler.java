package com.marketplace.marketplace_web.auth;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginDeviceSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {
    private final LoginDeviceTracker devices;

    public LoginDeviceSuccessHandler(LoginDeviceTracker devices) {
        this.devices = devices;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication auth)
            throws IOException, ServletException {
        devices.recordSuccessfulSignIn(request, auth.getName(), request.getParameter("deviceKey"));
        super.onAuthenticationSuccess(request, response, auth);
    }
}