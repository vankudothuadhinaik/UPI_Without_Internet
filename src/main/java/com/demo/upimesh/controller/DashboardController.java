package com.demo.upimesh.controller;

import org.springframework.stereotype.Controller;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@Profile("dev")
public class DashboardController {

    @GetMapping("/")
    public String home() {
        return "dashboard";
    }

    @GetMapping("/qr-demo")
    public String qrDemo() {
        return "qr-demo";
    }
}
