package com.mariuszilinskas.streamix.security.config;

import com.mariuszilinskas.streamix.security.filter.HttpApiKeyFilter;
import com.mariuszilinskas.streamix.security.filter.RoleAuthenticationFilter;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@AutoConfiguration(beforeName = "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration")
@EnableMethodSecurity
@EnableConfigurationProperties(SecurityProperties.class)
public class StreamixSecurityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(HttpApiKeyFilter.class)
    public HttpApiKeyFilter httpApiKeyFilter(InboundApiKeyService inboundApiKeyService) {
        return new HttpApiKeyFilter(inboundApiKeyService);
    }

    @Bean
    @ConditionalOnMissingBean(InboundApiKeyService.class)
    public InboundApiKeyServiceImpl inboundApiKeyService(SecurityProperties securityProperties) {
        return new InboundApiKeyServiceImpl(securityProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public OutboundApiKeyServiceImpl outboundApiKeyService(SecurityProperties securityProperties) {
        return new OutboundApiKeyServiceImpl(securityProperties);
    }

    @Bean
    @ConditionalOnMissingBean(RoleAuthenticationFilter.class)
    public RoleAuthenticationFilter roleAuthenticationFilter() {
        return new RoleAuthenticationFilter();
    }

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            HttpApiKeyFilter httpApiKeyFilter,
            RoleAuthenticationFilter roleAuthenticationFilter
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .addFilterBefore(httpApiKeyFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(roleAuthenticationFilter, HttpApiKeyFilter.class)
                .build();
    }

}
