package io.github.howtis.nestedmultipart;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Registers the {@link NestedMultipartArgumentResolver} into Spring MVC's
 * argument resolver chain. This configuration is automatically activated
 * through the {@code AutoConfiguration.imports} mechanism.
 */
@AutoConfiguration
public class NestedMultipartAutoConfiguration implements WebMvcConfigurer {

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new NestedMultipartArgumentResolver());
    }
}
