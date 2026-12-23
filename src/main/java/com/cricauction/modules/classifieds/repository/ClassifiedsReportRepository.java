package com.cricauction.modules.classifieds.repository;

import com.cricauction.modules.classifieds.entity.ClassifiedsReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClassifiedsReportRepository extends JpaRepository<ClassifiedsReport, Long> {
}
