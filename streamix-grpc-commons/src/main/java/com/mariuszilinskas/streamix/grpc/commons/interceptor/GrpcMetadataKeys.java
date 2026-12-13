package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.web.constant.Headers;
import io.grpc.Metadata;

final class GrpcMetadataKeys {

    static final Metadata.Key<String> SERVICE_NAME_KEY =
            Metadata.Key.of(Headers.SERVICE_NAME_HEADER, Metadata.ASCII_STRING_MARSHALLER);

    static final Metadata.Key<String> API_KEY_KEY =
            Metadata.Key.of(Headers.API_KEY_HEADER, Metadata.ASCII_STRING_MARSHALLER);

    private GrpcMetadataKeys() {}

}
