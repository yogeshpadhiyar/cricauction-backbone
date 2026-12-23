package com.cricauction.modules.scoring.repository;

import com.cricauction.modules.scoring.entity.DeliveryCoordinates;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryCoordinatesRepository extends JpaRepository<DeliveryCoordinates, Long> {
    Optional<DeliveryCoordinates> findByDeliveryId(Long deliveryId);
}
