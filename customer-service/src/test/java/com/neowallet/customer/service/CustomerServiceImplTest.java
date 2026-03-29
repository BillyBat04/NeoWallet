package com.neowallet.customer.service;

import com.neowallet.customer.dto.request.CreateCustomerRequest;
import com.neowallet.customer.dto.request.UpdateKycRequest;
import com.neowallet.customer.dto.response.CustomerResponse;
import com.neowallet.customer.entity.Customer;
import com.neowallet.customer.entity.enums.CustomerStatus;
import com.neowallet.customer.entity.enums.KycStatus;
import com.neowallet.customer.exception.CustomerNotFoundException;
import com.neowallet.customer.exception.DuplicateCustomerException;
import com.neowallet.customer.repository.CustomerRepository;
import com.neowallet.customer.service.impl.CustomerServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private Customer customer;
    private CreateCustomerRequest createRequest;

    @BeforeEach
    void setUp() {
        customer = Customer.builder()
                .id("cust-1")
                .keycloakId("kc-1")
                .fullName("Nguyen Van A")
                .email("a@example.com")
                .phoneNumber("0901234567")
                .kycStatus(KycStatus.PENDING)
                .status(CustomerStatus.ACTIVE)
                .build();

        createRequest = CreateCustomerRequest.builder()
                .fullName("Nguyen Van A")
                .email("a@example.com")
                .phoneNumber("0901234567")
                .build();
    }

    @Test
    void createCustomer_success() {
        when(customerRepository.existsByEmail(anyString())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(anyString())).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);

        CustomerResponse response = customerService.createCustomer("kc-1", createRequest);

        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("a@example.com");
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void createCustomer_duplicateEmail_throws() {
        when(customerRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer("kc-1", createRequest))
                .isInstanceOf(DuplicateCustomerException.class)
                .hasMessageContaining("Email already registered");

        verify(customerRepository, never()).save(any());
    }

    @Test
    void createCustomer_duplicatePhone_throws() {
        when(customerRepository.existsByEmail(anyString())).thenReturn(false);
        when(customerRepository.existsByPhoneNumber(anyString())).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer("kc-1", createRequest))
                .isInstanceOf(DuplicateCustomerException.class)
                .hasMessageContaining("Phone number already registered");

        verify(customerRepository, never()).save(any());
    }

    @Test
    void getCustomerById_active_success() {
        when(customerRepository.findByIdAndStatus("cust-1", CustomerStatus.ACTIVE))
                .thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getCustomerById("cust-1");

        assertThat(response.getId()).isEqualTo("cust-1");
    }

    @Test
    void getCustomerById_notFound_throws() {
        when(customerRepository.findByIdAndStatus(anyString(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerById("not-exist"))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void getCustomerByKeycloakId_success() {
        when(customerRepository.findByKeycloakId("kc-1")).thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getCustomerByKeycloakId("kc-1");

        assertThat(response.getKeycloakId()).isEqualTo("kc-1");
    }

    @Test
    void getCustomerByKeycloakId_notFound_throws() {
        when(customerRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerByKeycloakId("kc-x"))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void updateKyc_success() {
        UpdateKycRequest kycRequest = UpdateKycRequest.builder()
                .nationalId("123456789")
                .fullName("Nguyen Van A")
                .dateOfBirth("1990-01-01")
                .address("Ha Noi")
                .build();

        when(customerRepository.findByKeycloakId("kc-1")).thenReturn(Optional.of(customer));
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);

        CustomerResponse response = customerService.updateKyc("kc-1", kycRequest);

        assertThat(response).isNotNull();
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void updateKyc_customerNotFound_throws() {
        when(customerRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());

        UpdateKycRequest kycRequest = UpdateKycRequest.builder()
                .nationalId("123456789")
                .fullName("Nguyen Van A")
                .build();

        assertThatThrownBy(() -> customerService.updateKyc("kc-x", kycRequest))
                .isInstanceOf(CustomerNotFoundException.class);
    }

    @Test
    void deactivateCustomer_success() {
        when(customerRepository.findByKeycloakId("kc-1")).thenReturn(Optional.of(customer));

        customerService.deactivateCustomer("kc-1");

        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.INACTIVE);
        verify(customerRepository).save(customer);
    }

    @Test
    void deactivateCustomer_notFound_throws() {
        when(customerRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.deactivateCustomer("kc-x"))
                .isInstanceOf(CustomerNotFoundException.class);
    }
}
