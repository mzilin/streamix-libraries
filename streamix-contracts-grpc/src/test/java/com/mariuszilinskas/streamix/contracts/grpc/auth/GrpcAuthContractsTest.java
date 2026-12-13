package com.mariuszilinskas.streamix.contracts.grpc.auth;

import com.google.protobuf.Descriptors.FieldDescriptor;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserAuthority;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrpcAuthContractsTest {

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForVerifyPasswordRequest() {
        List<String> fields = VerifyPasswordRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id", "password"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeVerifyPasswordRequest() throws Exception {
        VerifyPasswordRequest request = VerifyPasswordRequest.newBuilder()
                .setUserId("user-uuid-123")
                .setPassword("hashed-password")
                .build();

        VerifyPasswordRequest result = VerifyPasswordRequest.parseFrom(request.toByteArray());

        assertEquals(request.getUserId(), result.getUserId());
        assertEquals(request.getPassword(), result.getPassword());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForIssueTokensRequest() {
        List<String> fields = IssueTokensRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id", "roles", "authorities", "status"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeIssueTokensRequest() throws Exception {
        IssueTokensRequest request = IssueTokensRequest.newBuilder()
                .setUserId("user-uuid-123")
                .addRoles(UserRole.USER_ROLE_USER)
                .addAuthorities(UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS)
                .setStatus(UserStatus.USER_STATUS_ACTIVE)
                .build();

        IssueTokensRequest result = IssueTokensRequest.parseFrom(request.toByteArray());

        assertEquals(request.getUserId(), result.getUserId());
        assertEquals(request.getRolesList(), result.getRolesList());
        assertEquals(request.getAuthoritiesList(), result.getAuthoritiesList());
        assertEquals(request.getStatus(), result.getStatus());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForIssueTokensResponse() {
        List<String> fields = IssueTokensResponse.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("access_token", "refresh_token"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeIssueTokensResponse() throws Exception {
        IssueTokensResponse response = IssueTokensResponse.newBuilder()
                .setAccessToken("access-token-value")
                .setRefreshToken("refresh-token-value")
                .build();

        IssueTokensResponse result = IssueTokensResponse.parseFrom(response.toByteArray());

        assertEquals(response.getAccessToken(), result.getAccessToken());
        assertEquals(response.getRefreshToken(), result.getRefreshToken());
    }

}
