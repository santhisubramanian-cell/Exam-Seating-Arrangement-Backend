package com.examseat.repository;

import com.examseat.model.Subject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, String> {
    
    @Query("SELECT s FROM Subject s WHERE " +
           "(:deptCode IS NULL OR s.department.code = :deptCode) AND " +
           "(:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(s.code) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Subject> findWithFilters(
        @Param("deptCode") String deptCode, 
        @Param("search") String search, 
        Pageable pageable
    );

    List<Subject> findByDepartmentCode(String deptCode);
}
