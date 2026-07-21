package com.examseat.repository;

import com.examseat.model.CollegeSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CollegeSettingsRepository extends JpaRepository<CollegeSettings, Long> {
}
