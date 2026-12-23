package com.cricauction.modules.marketplace.repository;

import com.cricauction.modules.marketplace.entity.MarketplaceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MarketplaceReportRepository extends JpaRepository<MarketplaceReport, Long> {
}
