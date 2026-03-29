package com.neowallet.customer.service;

import com.neowallet.customer.dto.request.CreateCustomerRequest;
import com.neowallet.customer.dto.request.UpdateKycRequest;
import com.neowallet.customer.dto.response.CustomerResponse;

public interface CustomerService {

    CustomerResponse createCustomer(String keycloakId, CreateCustomerRequest request);

    CustomerResponse getCustomerById(String id);

    CustomerResponse getCustomerByKeycloakId(String keycloakId);

    CustomerResponse updateKyc(String keycloakId, UpdateKycRequest request);

    void deactivateCustomer(String keycloakId);
}
