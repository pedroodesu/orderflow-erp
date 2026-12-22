package io.github.pedroodesu.orderflow.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Describes the API in the generated OpenAPI document and in Swagger UI. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI orderFlowOpenApi() {
        return new OpenAPI().info(new Info()
                .title("OrderFlow ERP API")
                .description("Order-to-Cash process on Oracle Database: orders, stock, "
                        + "invoices, payments, general ledger and financial reports.")
                .version("0.1.0")
                .license(new License().name("MIT")));
    }
}
