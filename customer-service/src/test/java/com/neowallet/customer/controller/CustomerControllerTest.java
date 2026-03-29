package com.neowallet.customer.controller;

import com.neowallet.customer.dto.request.CreateCustomerRequest;
import com.neowallet.customer.dto.request.UpdateKycRequest;
import com.neowallet.customer.dto.response.CustomerResponse;
import com.neowallet.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    @Mock
    private CustomerService customerService;

    @InjectMocks
    private CustomerController customerController;

    @Test
    void register_returnsCreatedResponse() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "kc-1").build();
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .fullName("Nguyen Van A")
                .email("a@example.com")
                .phoneNumber("0901234567")
                .build();
        CustomerResponse response = CustomerResponse.builder().id("cust-1").keycloakId("kc-1").build();

        when(customerService.createCustomer(eq("kc-1"), any(CreateCustomerRequest.class))).thenReturn(response);

        ResponseEntity<CustomerResponse> result = customerController.register(jwt, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void getMyProfile_returnsServiceResponse() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "kc-1").build();
        CustomerResponse response = CustomerResponse.builder().id("cust-1").keycloakId("kc-1").build();
        when(customerService.getCustomerByKeycloakId("kc-1")).thenReturn(response);

        ResponseEntity<CustomerResponse> result = customerController.getMyProfile(jwt);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void getById_returnsServiceResponse() {
        CustomerResponse response = CustomerResponse.builder().id("cust-1").build();
        when(customerService.getCustomerById("cust-1")).thenReturn(response);

        ResponseEntity<CustomerResponse> result = customerController.getById("cust-1");

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void submitKyc_returnsUpdatedProfile() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "kc-1").build();
        UpdateKycRequest request = UpdateKycRequest.builder()
                .nationalId("123456789")
                .fullName("Nguyen Van A")
                .dateOfBirth("1990-01-01")
                .address("Ha Noi")
                .build();
        CustomerResponse response = CustomerResponse.builder().id("cust-1").build();
        when(customerService.updateKyc(eq("kc-1"), any(UpdateKycRequest.class))).thenReturn(response);

        ResponseEntity<CustomerResponse> result = customerController.submitKyc(jwt, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(response);
    }

    @Test
    void deactivate_returnsNoContent() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "kc-1").build();

        ResponseEntity<Void> result = customerController.deactivate(jwt);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(customerService).deactivateCustomer("kc-1");
    }
}
