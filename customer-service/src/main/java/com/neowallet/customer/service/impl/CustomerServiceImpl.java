package com.neowallet.customer.service.impl;

import com.neowallet.customer.dto.request.CreateCustomerRequest;
import com.neowallet.customer.dto.request.UpdateKycRequest;
import com.neowallet.customer.dto.response.CustomerResponse;
import com.neowallet.customer.entity.Customer;
import com.neowallet.customer.entity.enums.CustomerStatus;
import com.neowallet.customer.entity.enums.KycStatus;
import com.neowallet.customer.exception.CustomerNotFoundException;
import com.neowallet.customer.exception.DuplicateCustomerException;
import com.neowallet.customer.repository.CustomerRepository;
import com.neowallet.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional
    public CustomerResponse createCustomer(String keycloakId, CreateCustomerRequest request) {
        if (customerRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateCustomerException("Email already registered: " + request.getEmail());
        }
        if (customerRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new DuplicateCustomerException("Phone number already registered: " + request.getPhoneNumber());
        }

        Customer customer = Customer.builder()
                .keycloakId(keycloakId)
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .dateOfBirth(request.getDateOfBirth())
                .address(request.getAddress())
                .build();

        customerRepository.save(customer);
        log.info("Created customer profile for keycloakId={}", keycloakId);
        return toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(String id) {
        Customer customer = customerRepository.findByIdAndStatus(id, CustomerStatus.ACTIVE)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found: " + id));
        return toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByKeycloakId(String keycloakId) {
        Customer customer = customerRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found for keycloakId: " + keycloakId));
        return toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateKyc(String keycloakId, UpdateKycRequest request) {
        Customer customer = customerRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found for keycloakId: " + keycloakId));

        customer.setNationalId(request.getNationalId());
        customer.setFullName(request.getFullName());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setAddress(request.getAddress());
        customer.setKycStatus(KycStatus.VERIFIED);

        customerRepository.save(customer);
        log.info("KYC verified for keycloakId={}", keycloakId);
        return toResponse(customer);
    }

    @Override
    @Transactional
    public void deactivateCustomer(String keycloakId) {
        Customer customer = customerRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found for keycloakId: " + keycloakId));

        customer.setStatus(CustomerStatus.INACTIVE);
        customerRepository.save(customer);
        log.info("Soft-deleted customer keycloakId={}", keycloakId);
    }

    private CustomerResponse toResponse(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .keycloakId(customer.getKeycloakId())
                .fullName(customer.getFullName())
                .email(customer.getEmail())
                .phoneNumber(customer.getPhoneNumber())
                .dateOfBirth(customer.getDateOfBirth())
                .address(customer.getAddress())
                .kycStatus(customer.getKycStatus())
                .status(customer.getStatus())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }
}
