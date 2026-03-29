package com.neowallet.wallet.repository;

import com.neowallet.wallet.entity.Wallet;
import com.neowallet.wallet.entity.enums.WalletStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, String> {

    Optional<Wallet> findByCustomerId(String customerId);

    Optional<Wallet> findByIdAndStatus(String id, WalletStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id AND w.status = 'ACTIVE'")
    Optional<Wallet> findByIdForUpdate(String id);

    boolean existsByCustomerId(String customerId);
}
