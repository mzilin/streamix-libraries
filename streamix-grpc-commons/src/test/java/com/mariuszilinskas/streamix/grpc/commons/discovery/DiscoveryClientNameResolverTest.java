package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.EquivalentAddressGroup;
import io.grpc.NameResolver;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscoveryClientNameResolverTest {

    @Mock
    private DiscoveryClient discoveryClient;

    @Mock
    private NameResolver.Listener2 listener;

    private DiscoveryClientNameResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new DiscoveryClientNameResolver("my-service", discoveryClient, Runnable::run);
    }

    @Test
    void resolvesInstanceUsingServicePort() {
        ServiceInstance instance = instance("10.0.0.1", 9090, Map.of());
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        List<EquivalentAddressGroup> addresses = result.getAddressesOrError().getValue();
        assertThat(addresses).hasSize(1);
        InetSocketAddress addr = (InetSocketAddress) addresses.get(0).getAddresses().get(0);
        assertThat(addr.getHostString()).isEqualTo("10.0.0.1");
        assertThat(addr.getPort()).isEqualTo(9090);
    }

    @Test
    void fallsBackToServicePortWhenMetadataIsNull() {
        ServiceInstance instance = instance("10.0.0.1", 9090, null);
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        InetSocketAddress addr = (InetSocketAddress) result.getAddressesOrError().getValue().get(0).getAddresses().get(0);
        assertThat(addr.getPort()).isEqualTo(9090);
    }

    @Test
    void resolvesGrpcPortFromInstanceMetadata() {
        ServiceInstance instance = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9090"));
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        InetSocketAddress addr = (InetSocketAddress) result.getAddressesOrError().getValue().get(0).getAddresses().get(0);
        assertThat(addr.getPort()).isEqualTo(9090);
    }

    @Test
    void resolvesMultipleInstances() {
        ServiceInstance a = instance("10.0.0.1", 9090, Map.of());
        ServiceInstance b = instance("10.0.0.2", 9090, Map.of());
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(a, b));

        resolver.start(listener);

        assertThat(captureResult().getAddressesOrError().getValue()).hasSize(2);
    }

    @Test
    void reportsUnavailableWhenNoInstancesFound() {
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of());

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        assertThat(result.getAddressesOrError().getStatus().getCode()).isEqualTo(Status.Code.UNAVAILABLE);
    }

    @Test
    void refreshTriggersFreshLookup() {
        ServiceInstance instance = instance("10.0.0.1", 9090, Map.of());
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);
        resolver.refresh();

        verify(listener, times(2)).onResult2(any());
    }

    @Test
    void doesNotPublishAfterShutdown() {
        ServiceInstance instance = instance("10.0.0.1", 9090, Map.of());
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));
        resolver.start(listener);
        resolver.shutdown();
        resolver.refresh();

        verify(listener, times(1)).onResult2(any());
    }

    @Test
    void reportsUnavailableWhenDiscoveryThrows() {
        when(discoveryClient.getInstances("my-service")).thenThrow(new RuntimeException("Eureka down"));

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        assertThat(result.getAddressesOrError().getStatus().getCode()).isEqualTo(Status.Code.UNAVAILABLE);
    }

    @Test
    void serviceAuthorityMatchesServiceName() {
        assertThat(resolver.getServiceAuthority()).isEqualTo("my-service");
    }

    private NameResolver.ResolutionResult captureResult() {
        ArgumentCaptor<NameResolver.ResolutionResult> captor = ArgumentCaptor.forClass(NameResolver.ResolutionResult.class);
        verify(listener).onResult2(captor.capture());
        return captor.getValue();
    }

    private ServiceInstance instance(String host, int port, Map<String, String> metadata) {
        ServiceInstance instance = mock(ServiceInstance.class);
        when(instance.getHost()).thenReturn(host);
        when(instance.getPort()).thenReturn(port);
        when(instance.getMetadata()).thenReturn(metadata);
        return instance;
    }

}
