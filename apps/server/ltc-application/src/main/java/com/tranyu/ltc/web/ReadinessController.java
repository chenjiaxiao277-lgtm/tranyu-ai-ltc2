package com.tranyu.ltc.web;

import com.tranyu.ltc.foundation.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/ltc/v1.0/public")
public class ReadinessController {
    @GetMapping("/ready")
    public ApiResponse<?> ready(HttpServletRequest request) {
        return ApiResponse.success(Map.of("service", "tranyu-ltc-server", "status", "ready"),
                String.valueOf(request.getAttribute("requestId")));
    }
}
