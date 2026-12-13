package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;

import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.API_KEY_KEY;
import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.SERVICE_NAME_KEY;

@Order(1)
@RequiredArgsConstructor
public final class GrpcApiKeyServerInterceptor implements ServerInterceptor {

    private final InboundApiKeyService inboundApiKeyService;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next
    ) {
        String callerServiceName = headers.get(SERVICE_NAME_KEY);
        String apiKey = headers.get(API_KEY_KEY);

        if (!inboundApiKeyService.isValidApiKey(callerServiceName, apiKey)) {
            call.close(
                    Status.UNAUTHENTICATED.withDescription("Invalid or missing gRPC credentials"),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {};
        }

        return next.startCall(call, headers);
    }

}
