package io.github.howtis.nestedmultipart;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.reactive.config.WebFluxConfigurer;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.reactive.result.method.annotation.ArgumentResolverConfigurer;

/**
 * Registers the {@link ReactiveNestedMultipartArgumentResolver} into Spring WebFlux's
 * argument resolver chain. This configuration is activated only in Reactive web
 * applications through the {@code AutoConfiguration.imports} mechanism.
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class ReactiveNestedMultipartAutoConfiguration implements WebFluxConfigurer {

    private final ObjectProvider<jakarta.validation.Validator> validatorProvider;

    public ReactiveNestedMultipartAutoConfiguration(ObjectProvider<jakarta.validation.Validator> validatorProvider) {
        this.validatorProvider = validatorProvider;
    }

    @Override
    public void configureArgumentResolvers(ArgumentResolverConfigurer configurer) {
        configurer.addCustomResolver(new ReactiveNestedMultipartArgumentResolver(
                validatorProvider.getIfAvailable()));
    }
}
