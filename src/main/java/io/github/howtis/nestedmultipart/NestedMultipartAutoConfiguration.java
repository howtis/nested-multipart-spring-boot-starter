package io.github.howtis.nestedmultipart;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Registers the {@link ServletNestedMultipartArgumentResolver} into Spring MVC's
 * argument resolver chain. This configuration is activated only in Servlet web
 * applications through the {@code AutoConfiguration.imports} mechanism.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class NestedMultipartAutoConfiguration implements WebMvcConfigurer {

    private final ObjectProvider<jakarta.validation.Validator> validatorProvider;

    public NestedMultipartAutoConfiguration(ObjectProvider<jakarta.validation.Validator> validatorProvider) {
        this.validatorProvider = validatorProvider;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new ServletNestedMultipartArgumentResolver(
                validatorProvider.getIfAvailable()));
    }
}
