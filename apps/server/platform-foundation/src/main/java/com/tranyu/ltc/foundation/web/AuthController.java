package com.tranyu.ltc.foundation.web;

import com.tranyu.ltc.foundation.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/ltc/v1.0/auth")
public class AuthController {
    @GetMapping("/csrf")
    public ApiResponse<?> csrf(CsrfToken csrfToken, HttpServletRequest request) {
        return ApiResponse.success(Map.of(
                "headerName", csrfToken.getHeaderName(),
                "token", csrfToken.getToken()),
                String.valueOf(request.getAttribute("requestId")));
    }
}
