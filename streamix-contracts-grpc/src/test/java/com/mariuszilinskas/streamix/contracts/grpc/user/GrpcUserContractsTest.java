package com.mariuszilinskas.streamix.contracts.grpc.user;

import com.google.protobuf.Descriptors.FieldDescriptor;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserAuthority;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.common.UserStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GrpcUserContractsTest {

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForGetAuthDetailsByEmailRequest() {
        List<String> fields = GetAuthDetailsByEmailRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("email"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetAuthDetailsByEmailRequest() throws Exception {
        GetAuthDetailsByEmailRequest request = GetAuthDetailsByEmailRequest.newBuilder()
                .setEmail("john.doe@example.com")
                .build();

        GetAuthDetailsByEmailRequest result = GetAuthDetailsByEmailRequest.parseFrom(request.toByteArray());

        assertEquals(request.getEmail(), result.getEmail());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForGetAuthDetailsByUserIdRequest() {
        List<String> fields = GetAuthDetailsByUserIdRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetAuthDetailsByUserIdRequest() throws Exception {
        GetAuthDetailsByUserIdRequest request = GetAuthDetailsByUserIdRequest.newBuilder()
                .setUserId("user-uuid-123")
                .build();

        GetAuthDetailsByUserIdRequest result = GetAuthDetailsByUserIdRequest.parseFrom(request.toByteArray());

        assertEquals(request.getUserId(), result.getUserId());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForGetUserRequest() {
        List<String> fields = GetUserRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeGetUserRequest() throws Exception {
        GetUserRequest request = GetUserRequest.newBuilder()
                .setUserId("user-uuid-123")
                .build();

        GetUserRequest result = GetUserRequest.parseFrom(request.toByteArray());

        assertEquals(request.getUserId(), result.getUserId());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForAuthDetailsResponse() {
        List<String> fields = AuthDetailsResponse.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id", "roles", "authorities", "status"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeAuthDetailsResponse() throws Exception {
        AuthDetailsResponse response = AuthDetailsResponse.newBuilder()
                .setUserId("user-uuid-123")
                .addRoles(UserRole.USER_ROLE_USER)
                .addAuthorities(UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS)
                .setStatus(UserStatus.USER_STATUS_ACTIVE)
                .build();

        AuthDetailsResponse result = AuthDetailsResponse.parseFrom(response.toByteArray());

        assertEquals(response.getUserId(), result.getUserId());
        assertEquals(response.getRolesList(), result.getRolesList());
        assertEquals(response.getAuthoritiesList(), result.getAuthoritiesList());
        assertEquals(response.getStatus(), result.getStatus());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForUserResponse() {
        List<String> fields = UserResponse.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("first_name", "last_name", "email"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserResponse() throws Exception {
        UserResponse response = UserResponse.newBuilder()
                .setFirstName("John")
                .setLastName("Doe")
                .setEmail("john.doe@example.com")
                .build();

        UserResponse result = UserResponse.parseFrom(response.toByteArray());

        assertEquals(response.getFirstName(), result.getFirstName());
        assertEquals(response.getLastName(), result.getLastName());
        assertEquals(response.getEmail(), result.getEmail());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForRegisterUserRequest() {
        List<String> fields = RegisterUserRequest.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("registration_id", "first_name", "last_name", "email", "country"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeRegisterUserRequest() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.newBuilder()
                .setRegistrationId("reg-id-123")
                .setFirstName("John")
                .setLastName("Doe")
                .setEmail("john.doe@example.com")
                .setCountry("US")
                .build();

        RegisterUserRequest result = RegisterUserRequest.parseFrom(request.toByteArray());

        assertEquals(request.getRegistrationId(), result.getRegistrationId());
        assertEquals(request.getFirstName(), result.getFirstName());
        assertEquals(request.getLastName(), result.getLastName());
        assertEquals(request.getEmail(), result.getEmail());
        assertEquals(request.getCountry(), result.getCountry());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectFieldsForRegisterUserResponse() {
        List<String> fields = RegisterUserResponse.getDescriptor().getFields()
                .stream().map(FieldDescriptor::getName).toList();
        assertEquals(List.of("user_id", "email", "first_name"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeRegisterUserResponse() throws Exception {
        RegisterUserResponse response = RegisterUserResponse.newBuilder()
                .setUserId("user-uuid-123")
                .setEmail("john.doe@example.com")
                .setFirstName("John")
                .build();

        RegisterUserResponse result = RegisterUserResponse.parseFrom(response.toByteArray());

        assertEquals(response.getUserId(), result.getUserId());
        assertEquals(response.getEmail(), result.getEmail());
        assertEquals(response.getFirstName(), result.getFirstName());
    }

}
