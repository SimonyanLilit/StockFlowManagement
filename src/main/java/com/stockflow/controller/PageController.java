package com.stockflow.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Exposes HTTP endpoints for page operations.
 */
@Controller
@Hidden
public class PageController {
    private final String currency;

    public PageController(@Value("${stockflow.currency:AMD}") String currency) {
        this.currency = currency;
    }

    @GetMapping({"/", "/index.html"})
    public String login() {
        return "pages/login";
    }

    /**
     * Returns the authenticated workspace view name.
     *
     * @param model model used by the operation
     * @return result produced by the operation
     */
    @GetMapping("/app.html")
    public String workspace(Model model) {
        model.addAttribute("currency", currency);
        return "pages/app";
    }
}
