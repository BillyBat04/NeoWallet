package com.neowallet.transaction.repository;

import com.neowallet.transaction.entity.TransactionRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransactionRecordRepository extends JpaRepository<TransactionRecord, String> {

    Optional<TransactionRecord> findByIdempotencyKey(String idempotencyKey);
}
