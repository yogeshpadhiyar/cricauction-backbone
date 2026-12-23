package com.cricauction.modules.subscription.repository;

import com.cricauction.modules.subscription.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {
    List<SubscriptionPlan> findByIsActiveTrueOrderByPriceInrAsc();
    Optional<SubscriptionPlan> findByPlanId(String planId);
}
