package com.mariuszilinskas.streamix.security.service;

public interface InboundApiKeyService {

    boolean isValidApiKey(String callerServiceName, String providedKey);

}
