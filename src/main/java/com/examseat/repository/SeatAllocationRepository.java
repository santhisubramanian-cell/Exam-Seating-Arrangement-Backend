package com.examseat.repository;

import com.examseat.model.SeatAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SeatAllocationRepository extends JpaRepository<SeatAllocation, Long> {
    List<SeatAllocation> findByStudentId(Long studentId);
    List<SeatAllocation> findByStudentSinNo(String sinNo);
}
