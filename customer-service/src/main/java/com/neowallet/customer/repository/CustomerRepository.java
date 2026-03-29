package com.neowallet.customer.repository;

import com.neowallet.customer.entity.Customer;
import com.neowallet.customer.entity.enums.CustomerStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, String> {

    Optional<Customer> findByKeycloakId(String keycloakId);

    Optional<Customer> findByIdAndStatus(String id, CustomerStatus status);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);
}
