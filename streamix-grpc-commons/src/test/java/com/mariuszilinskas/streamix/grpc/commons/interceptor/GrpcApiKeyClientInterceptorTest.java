package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import com.mariuszilinskas.streamix.web.constant.Headers;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrpcApiKeyClientInterceptorTest {

    private static final String CALLER_SERVICE = "auth-identity";
    private static final String TARGET_SERVICE = "users-account";
    private static final String API_KEY = "secret-key";

    private static final Metadata.Key<String> SERVICE_NAME_KEY =
            Metadata.Key.of(Headers.SERVICE_NAME_HEADER, Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> API_KEY_KEY =
            Metadata.Key.of(Headers.API_KEY_HEADER, Metadata.ASCII_STRING_MARSHALLER);

    private final SecurityProperties securityProperties =
            new SecurityProperties(CALLER_SERVICE, Map.of(), Map.of());

    @Mock
    private OutboundApiKeyService outboundApiKeyService;

    @Mock
    private Channel channel;

    @Mock
    @SuppressWarnings("rawtypes")
    private ClientCall clientCall;

    @Test
    @SuppressWarnings("unchecked")
    void addsServiceNameAndApiKeyToOutgoingMetadata() {
        when(outboundApiKeyService.getApiKey(TARGET_SERVICE)).thenReturn(API_KEY);
        when(channel.newCall(any(), any())).thenReturn(clientCall);

        var interceptor = new GrpcApiKeyClientInterceptor(TARGET_SERVICE, securityProperties, outboundApiKeyService);

        MethodDescriptor<Object, Object> method = mock(MethodDescriptor.class);
        ClientCall<Object, Object> call = interceptor.interceptCall(method, CallOptions.DEFAULT, channel);

        Metadata headers = new Metadata();
        call.start(mock(ClientCall.Listener.class), headers);

        assertThat(headers.get(SERVICE_NAME_KEY)).isEqualTo(CALLER_SERVICE);
        assertThat(headers.get(API_KEY_KEY)).isEqualTo(API_KEY);
    }

    @Test
    @SuppressWarnings("unchecked")
    void replacesExistingMetadataKeys() {
        when(outboundApiKeyService.getApiKey(TARGET_SERVICE)).thenReturn(API_KEY);
        when(channel.newCall(any(), any())).thenReturn(clientCall);

        var interceptor = new GrpcApiKeyClientInterceptor(TARGET_SERVICE, securityProperties, outboundApiKeyService);

        MethodDescriptor<Object, Object> method = mock(MethodDescriptor.class);
        ClientCall<Object, Object> call = interceptor.interceptCall(method, CallOptions.DEFAULT, channel);

        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, "stale-service");
        headers.put(API_KEY_KEY, "stale-key");
        call.start(mock(ClientCall.Listener.class), headers);

        assertThat(headers.getAll(SERVICE_NAME_KEY)).containsExactly(CALLER_SERVICE);
        assertThat(headers.getAll(API_KEY_KEY)).containsExactly(API_KEY);
    }

    @Test
    void throwsAtConstructionWhenServiceNameIsNull() {
        SecurityProperties noName = new SecurityProperties(null, Map.of(), Map.of());
        assertThatThrownBy(() -> new GrpcApiKeyClientInterceptor(TARGET_SERVICE, noName, outboundApiKeyService))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("streamix.security.service-name");
    }

    @Test
    void throwsAtConstructionWhenServiceNameIsBlank() {
        SecurityProperties blankName = new SecurityProperties("  ", Map.of(), Map.of());
        assertThatThrownBy(() -> new GrpcApiKeyClientInterceptor(TARGET_SERVICE, blankName, outboundApiKeyService))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("streamix.security.service-name");
    }

    @Test
    @SuppressWarnings("unchecked")
    void throwsAtCallTimeWhenOutboundKeyIsMissing() {
        when(outboundApiKeyService.getApiKey(TARGET_SERVICE))
                .thenThrow(new IllegalStateException("No outbound API key configured for service: " + TARGET_SERVICE));
        when(channel.newCall(any(), any())).thenReturn(clientCall);

        var interceptor = new GrpcApiKeyClientInterceptor(TARGET_SERVICE, securityProperties, outboundApiKeyService);

        MethodDescriptor<Object, Object> method = mock(MethodDescriptor.class);
        ClientCall<Object, Object> call = interceptor.interceptCall(method, CallOptions.DEFAULT, channel);

        assertThatThrownBy(() -> call.start(mock(ClientCall.Listener.class), new Metadata()))
                .isInstanceOf(IllegalStateException.class);
    }

}
