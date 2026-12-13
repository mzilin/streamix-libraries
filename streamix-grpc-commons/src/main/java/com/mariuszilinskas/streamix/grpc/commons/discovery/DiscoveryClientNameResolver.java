package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.EquivalentAddressGroup;
import io.grpc.NameResolver;
import io.grpc.Status;
import io.grpc.StatusOr;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

final class DiscoveryClientNameResolver extends NameResolver {

    private static final String GRPC_PORT_METADATA_KEY = "gRPC_port";

    private final String serviceName;
    private final DiscoveryClient discoveryClient;
    private final Executor executor;
    private final AtomicBoolean shutdown = new AtomicBoolean(false);
    private volatile Listener2 listener;

    DiscoveryClientNameResolver(String serviceName, DiscoveryClient discoveryClient, Executor executor) {
        this.serviceName = serviceName;
        this.discoveryClient = discoveryClient;
        this.executor = executor;
    }

    @Override
    public String getServiceAuthority() {
        return serviceName;
    }

    @Override
    public void start(Listener2 listener) {
        this.listener = listener;
        resolve();
    }

    @Override
    public void refresh() {
        resolve();
    }

    private void resolve() {
        Listener2 savedListener = this.listener;
        executor.execute(() -> {
            if (shutdown.get()) return;
            StatusOr<List<EquivalentAddressGroup>> addressesOrError;
            try {
                List<ServiceInstance> instances = discoveryClient.getInstances(serviceName);
                if (instances.isEmpty()) {
                    addressesOrError = StatusOr.fromStatus(Status.UNAVAILABLE
                            .withDescription("No instances of '" + serviceName + "' registered in service registry"));
                } else {
                    List<EquivalentAddressGroup> addresses = instances.stream()
                            .map(instance -> new EquivalentAddressGroup(
                                    new InetSocketAddress(instance.getHost(), grpcPort(instance))))
                            .toList();
                    addressesOrError = StatusOr.fromValue(addresses);
                }
            } catch (Exception e) {
                addressesOrError = StatusOr.fromStatus(Status.UNAVAILABLE
                        .withDescription("Discovery lookup failed for '" + serviceName + "': " + e.getMessage()));
            }
            if (!shutdown.get()) {
                savedListener.onResult2(NameResolver.ResolutionResult.newBuilder()
                        .setAddressesOrError(addressesOrError)
                        .build());
            }
        });
    }

    private int grpcPort(ServiceInstance instance) {
        Map<String, String> metadata = instance.getMetadata();
        if (metadata == null) return instance.getPort();
        String portStr = metadata.get(GRPC_PORT_METADATA_KEY);
        return portStr != null ? Integer.parseInt(portStr) : instance.getPort();
    }

    @Override
    public void shutdown() {
        shutdown.set(true);
    }

}
