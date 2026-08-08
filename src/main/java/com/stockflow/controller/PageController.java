package com.stockflow.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping({"/", "/index.html"})
    public String login() {
        return "pages/login";
    }

    @GetMapping("/app.html")
    public String workspace() {
        return "pages/app";
    }
}
