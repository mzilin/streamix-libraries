package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.NameResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscoveryClientNameResolverProviderTest {

    @Mock
    private DiscoveryClient discoveryClient;

    private DiscoveryClientNameResolverProvider provider;

    @BeforeEach
    void setUp() {
        provider = new DiscoveryClientNameResolverProvider(discoveryClient);
    }

    @Test
    void createsResolverForDiscoveryScheme() throws Exception {
        NameResolver resolver = provider.newNameResolver(new URI("discovery:///users-account"), args());
        assertThat(resolver).isNotNull();
    }

    @Test
    void returnsNullForUnknownScheme() throws Exception {
        NameResolver resolver = provider.newNameResolver(new URI("static://localhost:9090"), args());
        assertThat(resolver).isNull();
    }

    @Test
    void returnsNullForEmptyServiceName() throws Exception {
        NameResolver resolver = provider.newNameResolver(new URI("discovery:///"), args());
        assertThat(resolver).isNull();
    }

    @Test
    void schemeIsDiscovery() {
        assertThat(provider.getDefaultScheme()).isEqualTo("discovery");
    }

    @Test
    void isAvailable() {
        assertThat(provider.isAvailable()).isTrue();
    }

    @Test
    void priorityIsTen() {
        assertThat(provider.priority()).isEqualTo(10);
    }

    private NameResolver.Args args() {
        NameResolver.Args args = mock(NameResolver.Args.class);
        when(args.getOffloadExecutor()).thenReturn(Runnable::run);
        return args;
    }

}
