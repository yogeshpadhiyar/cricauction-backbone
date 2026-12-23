package com.cricauction.modules.subscription.repository;

import com.cricauction.modules.subscription.entity.SubscriptionPaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SubscriptionPaymentOrderRepository extends JpaRepository<SubscriptionPaymentOrder, Long> {
    Optional<SubscriptionPaymentOrder> findByOrderId(String orderId);
}
