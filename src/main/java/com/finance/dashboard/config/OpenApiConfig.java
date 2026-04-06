package com.finance.dashboard.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI financeDashboardOpenAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("Finance Dashboard API")
                        .description("""
                                Backend API for a Finance Dashboard system with role-based access control.
                                
                                **Roles and Permissions:**
                                | Role | Permissions |
                                |------|-------------|
                                | SUPER_ADMIN | Full system access, manage roles and config |
                                | ADMIN | Full CRUD on records and users |
                                | FINANCE_MANAGER | Approve/reject transactions, manage budgets |
                                | ANALYST | Read all data, generate reports |
                                | ACCOUNTANT | Create/edit financial records |
                                | AUDITOR | Read-only, all records including audit logs |
                                | VIEWER | Dashboard summary only |
                                
                                **Authentication:** Use `/api/auth/login` to obtain a Bearer token, then click **Authorize**.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Finance Dashboard Team")
                                .email("dev@finance-dashboard.com"))
                        .license(new License().name("MIT")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Enter your JWT token (without 'Bearer ' prefix)")));
    }
}
