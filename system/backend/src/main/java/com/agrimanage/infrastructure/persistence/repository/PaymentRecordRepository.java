package com.agrimanage.infrastructure.persistence.repository;

import com.agrimanage.infrastructure.persistence.entity.PaymentRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRecordRepository extends JpaRepository<PaymentRecordEntity, Long> {

    Optional<PaymentRecordEntity> findByPaymentNo(String paymentNo);

    List<PaymentRecordEntity> findByReceivableId(Long receivableId);

    List<PaymentRecordEntity> findByPayableId(Long payableId);
}
