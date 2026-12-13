package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;

import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.API_KEY_KEY;
import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.SERVICE_NAME_KEY;

public final class GrpcApiKeyClientInterceptor implements ClientInterceptor {

    private final String targetServiceName;
    private final String callerServiceName;
    private final OutboundApiKeyService outboundApiKeyService;

    public GrpcApiKeyClientInterceptor(
            String targetServiceName,
            SecurityProperties securityProperties,
            OutboundApiKeyService outboundApiKeyService
    ) {
        String name = securityProperties.serviceName();
        if (name == null || name.isBlank()) {
            throw new IllegalStateException("streamix.security.service-name must be configured");
        }
        this.targetServiceName = targetServiceName;
        this.callerServiceName = name;
        this.outboundApiKeyService = outboundApiKeyService;
    }

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> method,
            CallOptions callOptions,
            Channel next
    ) {
        return new ForwardingClientCall.SimpleForwardingClientCall<>(next.newCall(method, callOptions)) {
            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                headers.discardAll(SERVICE_NAME_KEY);
                headers.discardAll(API_KEY_KEY);
                headers.put(SERVICE_NAME_KEY, callerServiceName);
                headers.put(API_KEY_KEY, outboundApiKeyService.getApiKey(targetServiceName));
                super.start(responseListener, headers);
            }
        };
    }

}
