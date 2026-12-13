package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.NameResolver;
import io.grpc.NameResolverProvider;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.URI;

public final class DiscoveryClientNameResolverProvider extends NameResolverProvider {

    static final String SCHEME = "discovery";

    private final DiscoveryClient discoveryClient;

    public DiscoveryClientNameResolverProvider(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    @Override
    public NameResolver newNameResolver(URI targetUri, NameResolver.Args args) {
        if (!SCHEME.equals(targetUri.getScheme())) {
            return null;
        }
        String path = targetUri.getPath();
        String serviceName = (path != null && !path.isEmpty()) ? path.substring(1) : targetUri.getAuthority();
        if (serviceName == null || serviceName.isBlank()) {
            return null;
        }
        return new DiscoveryClientNameResolver(serviceName, discoveryClient, args.getOffloadExecutor());
    }

    @Override
    public String getDefaultScheme() {
        return SCHEME;
    }

    @Override
    protected boolean isAvailable() {
        return true;
    }

    @Override
    protected int priority() {
        return 10;
    }

}
