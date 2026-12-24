package com.org.pattern.structural.composite.spring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.CompositePropertySource;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

/**
 * Spring Boot — Composite Pattern
 *
 * CompositePropertySource is a textbook composite:
 * - Component : PropertySource<T>
 * - Leaf      : MapPropertySource, SystemEnvironmentPropertySource, PropertiesPropertySource
 * - Composite : CompositePropertySource — is a PropertySource, and holds other PropertySources
 *
 * It asks its children in the order they were added, and the first one that has the key wins.
 */

@Configuration
class PropertyConfig {

    // A plain bean to look at: the application's own Environment does not read from it.
    @Bean
    public CompositePropertySource compositeSource() {
        CompositePropertySource composite = new CompositePropertySource("app-config");
        // overrides first, because the first match wins
        composite.addPropertySource(new MapPropertySource("env-overrides", Map.of("app.timeout", "10s")));
        composite.addPropertySource(new MapPropertySource("defaults", Map.of("app.timeout", "30s", "app.retries", "3")));
        return composite;
    }
}

public class SpringCompositePropertySource {

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Spring Composite Pattern — PropertySource Demo ===");

        CompositePropertySource composite = new PropertyConfig().compositeSource();
        System.out.println("app.timeout = " + composite.getProperty("app.timeout")); // 10s, the override
        System.out.println("app.retries = " + composite.getProperty("app.retries")); // 3, only in the defaults

        System.out.println("""

            Where Spring Boot looks for a property, highest priority first (shortened):
              1. Command-line args            --server.port=9090
              2. SPRING_APPLICATION_JSON      env var JSON blob
              3. Java system properties       -Dserver.port=9090
              4. System environment vars      SERVER_PORT=9090
              5. application-{profile}.yml    profile-specific overrides
              6. application.yml              base config
              7. @PropertySource files        custom property files
              8. Default properties           SpringApplication.setDefaultProperties(...)
            """);
    }
}
