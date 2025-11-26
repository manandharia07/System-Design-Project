// TransferSagaRepository.java
package com.banking.orchestrator.repository;

import com.banking.orchestrator.entity.TransferSaga;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TransferSagaRepository extends JpaRepository<TransferSaga, String> {

    Optional<TransferSaga> findByTransferId(String transferId);
}
