package com.cricauction.modules.rainanddls.repository;

import com.cricauction.modules.rainanddls.entity.SuperOverDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SuperOverDeliveryRepository extends JpaRepository<SuperOverDelivery, Long> {
    List<SuperOverDelivery> findBySuperOverIdAndInningsNumberOrderByBallNumberAsc(Long superOverId, Integer inningsNumber);
}
