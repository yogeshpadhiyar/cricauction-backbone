package com.cricauction.modules.subscription.repository;

import com.cricauction.modules.subscription.entity.UserSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserSubscriptionRepository extends JpaRepository<UserSubscription, Long> {

    @Query("SELECT s FROM UserSubscription s JOIN FETCH s.plan WHERE s.user.id = :userId")
    Optional<UserSubscription> findByUserIdWithPlan(@Param("userId") Long userId);
}
