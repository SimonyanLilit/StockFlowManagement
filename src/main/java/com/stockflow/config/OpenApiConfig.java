package com.stockflow.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Configuration;

/** Configures the generated OpenAPI contract and bearer-token authentication scheme. */
@Configuration
@OpenAPIDefinition(
    info =
        @Info(
            title = "StockFlow API",
            version = "v1",
            description = "Inventory, purchasing, sales, identity, and administration API.",
            license = @License(name = "Proprietary")),
    tags = {
      @Tag(name = "Authentication", description = "Authentication and password workflows"),
      @Tag(name = "Inventory", description = "Products, warehouses, and stock operations"),
      @Tag(name = "Purchasing", description = "Purchase-order workflows"),
      @Tag(name = "Suppliers", description = "Supplier lifecycle operations"),
      @Tag(name = "Sales", description = "Sales-order workflows"),
      @Tag(name = "Customers", description = "Customer lifecycle operations"),
      @Tag(name = "Administration", description = "User and access-rule administration"),
      @Tag(name = "Audit", description = "Audit history queries"),
      @Tag(name = "Localization", description = "Localized interface messages")
    })
@SecurityScheme(
    name = OpenApiConfig.BEARER_SCHEME,
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT")
public class OpenApiConfig {
  public static final String BEARER_SCHEME = "bearerAuth";
}
