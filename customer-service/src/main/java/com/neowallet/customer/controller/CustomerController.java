package com.neowallet.customer.controller;

import com.neowallet.customer.dto.request.CreateCustomerRequest;
import com.neowallet.customer.dto.request.UpdateKycRequest;
import com.neowallet.customer.dto.response.CustomerResponse;
import com.neowallet.customer.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping("/register")
    public ResponseEntity<CustomerResponse> register(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateCustomerRequest request) {

        String keycloakId = jwt.getSubject();
        CustomerResponse response = customerService.createCustomer(keycloakId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<CustomerResponse> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(customerService.getCustomerByKeycloakId(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(customerService.getCustomerById(id));
    }
    @PatchMapping("/me/kyc")
    public ResponseEntity<CustomerResponse> submitKyc(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateKycRequest request) {

        return ResponseEntity.ok(customerService.updateKyc(jwt.getSubject(), request));
    }
    
    @DeleteMapping("/me")
    public ResponseEntity<Void> deactivate(@AuthenticationPrincipal Jwt jwt) {
        customerService.deactivateCustomer(jwt.getSubject());
        return ResponseEntity.noContent().build();
    }
}
