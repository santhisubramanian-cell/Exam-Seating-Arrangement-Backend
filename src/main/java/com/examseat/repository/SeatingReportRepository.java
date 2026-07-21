package com.examseat.repository;

import com.examseat.model.SeatingReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface SeatingReportRepository extends JpaRepository<SeatingReport, Long> {
    Optional<SeatingReport> findByReportCode(String reportCode);
}
