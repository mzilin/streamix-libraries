package com.mariuszilinskas.streamix.security.config;

import com.mariuszilinskas.streamix.security.filter.ApiKeyFilter;
import com.mariuszilinskas.streamix.security.filter.RoleAuthenticationFilter;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class StreamixSecurityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner =
            new WebApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            SecurityAutoConfiguration.class,
                            ServletWebSecurityAutoConfiguration.class,
                            StreamixSecurityAutoConfiguration.class
                    ));

    private final WebApplicationContextRunner securityContextRunner =
            new WebApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(
                            SecurityAutoConfiguration.class,
                            ServletWebSecurityAutoConfiguration.class,
                            StreamixSecurityAutoConfiguration.class
                    ));

    @Test
    void registersApiKeyFilterWhenInboundKeysAreConfigured() {
        contextRunner
                .withPropertyValues("streamix.security.inbound-keys.gateway=dummy-api-key")
                .run(context -> assertThat(context).hasSingleBean(ApiKeyFilter.class));
    }

    @Test
    void registersApiKeyFilterWhenNoInboundKeysAreConfigured() {
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(ApiKeyFilter.class));
    }

    @Test
    void doesNotRegisterApiKeyFilterWhenBeanAlreadyExists() {
        contextRunner
                .withPropertyValues("streamix.security.inbound-keys.gateway=dummy-api-key")
                .withBean(ApiKeyFilter.class, () -> new ApiKeyFilter(new SecurityProperties(null, null)))
                .run(context -> assertThat(context).hasSingleBean(ApiKeyFilter.class));
    }

    @Test
    void registersOutboundApiKeyServiceWhenOutboundKeysAreConfigured() {
        contextRunner
                .withPropertyValues("streamix.security.outbound-keys.service-b=dummy-outbound-key")
                .run(context -> assertThat(context).hasSingleBean(OutboundApiKeyServiceImpl.class));
    }

    @Test
    void registersOutboundApiKeyServiceWhenNoOutboundKeysAreConfigured() {
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(OutboundApiKeyServiceImpl.class));
    }

    @Test
    void doesNotRegisterOutboundApiKeyServiceWhenBeanAlreadyExists() {
        contextRunner
                .withPropertyValues("streamix.security.outbound-keys.service-b=dummy-outbound-key")
                .withBean(OutboundApiKeyServiceImpl.class, () -> new OutboundApiKeyServiceImpl(new SecurityProperties(null, null)))
                .run(context -> assertThat(context).hasSingleBean(OutboundApiKeyServiceImpl.class));
    }

    @Test
    void registersRoleAuthenticationFilter() {
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(RoleAuthenticationFilter.class));
    }

    @Test
    void doesNotRegisterRoleAuthenticationFilterWhenBeanAlreadyExists() {
        contextRunner
                .withBean(RoleAuthenticationFilter.class, RoleAuthenticationFilter::new)
                .run(context -> assertThat(context).hasSingleBean(RoleAuthenticationFilter.class));
    }

    @Test
    void registersSecurityFilterChainWhenSpringSecurityIsPresent() {
        securityContextRunner
                .run(context -> assertThat(context).hasSingleBean(SecurityFilterChain.class));
    }

    @Test
    void doesNotRegisterSecurityFilterChainWhenBeanAlreadyExists() {
        securityContextRunner
                .withBean(SecurityFilterChain.class, () -> mock(SecurityFilterChain.class))
                .run(context -> assertThat(context).hasSingleBean(SecurityFilterChain.class));
    }

}
