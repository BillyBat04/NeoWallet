package com.neowallet.customer.dto.response;

import com.neowallet.customer.entity.enums.CustomerStatus;
import com.neowallet.customer.entity.enums.KycStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CustomerResponse {

    private String id;
    private String keycloakId;
    private String fullName;
    private String email;
    private String phoneNumber;
    private String dateOfBirth;
    private String address;
    private KycStatus kycStatus;
    private CustomerStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
