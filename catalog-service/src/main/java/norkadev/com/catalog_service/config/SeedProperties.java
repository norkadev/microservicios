package norkadev.com.catalog_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

@Validated
@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(
        boolean enabled,
        @NotBlank String locationPattern) {
}
