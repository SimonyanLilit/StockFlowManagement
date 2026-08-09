package com.stockflow.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Exposes HTTP endpoints for page operations. */
@Controller
@Hidden
public class PageController {

  @GetMapping({"/", "/index.html"})
  public String login() {
    return "pages/login";
  }

  /** Returns the authenticated workspace view name. */
  @GetMapping("/app.html")
  public String workspace() {
    return "pages/app";
  }
}
