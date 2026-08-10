package com.stockflow.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockflow.service.MessageBundleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = PageController.class,
    properties = {
      "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration"
    })
@Import(MessageBundleService.class)
@AutoConfigureMockMvc(addFilters = false)
class PageControllerTests {
  @Autowired MockMvc mvc;

  @Test
  void rendersLoginFromComposedTemplate() throws Exception {
    mvc.perform(get("/").header("Accept-Language", "hy"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Մուտք գործեք ձեր հաշիվ")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/login.js")));
  }

  @Test
  void rendersWorkspaceFromComposedTemplate() throws Exception {
    mvc.perform(get("/app.html").header("Accept-Language", "ru"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Пользователи и роли")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("purchaseOrderModal")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("salesOrderModal")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("warehouseModal")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("categoryModal")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("warehousesPage")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("categoriesPage")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("transfersPage")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("reportsPage")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("movementsPage")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("/js/master-data.js")));
  }
}
