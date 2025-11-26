// TransactionRepository.java
package com.banking.transaction.repository;

import com.banking.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param; // ✅ ADD THIS IMPORT

import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByAccountIdOrderByTimestampDesc(@Param("accountId") Long accountId);

    List<Transaction> findByTransferIdOrderByTimestampDesc(@Param("transferId") String transferId);
}
