package com.examseat.repository;

import com.examseat.model.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findBySinNo(String sinNo);
    Optional<Student> findByRegNo(String regNo);
    boolean existsBySinNo(String sinNo);
    boolean existsByRegNo(String regNo);
    long countByDepartment(com.examseat.model.Department department);

    @Query("SELECT s FROM Student s WHERE " +
           "(:year IS NULL OR s.year = :year) AND " +
           "(:deptCode IS NULL OR s.department.code = :deptCode) AND " +
           "(:search IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(s.regNo) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(s.sinNo) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Student> findWithFilters(
        @Param("year") Integer year, 
        @Param("deptCode") String deptCode, 
        @Param("search") String search, 
        Pageable pageable
    );

    @Query("SELECT s FROM Student s WHERE s.year IN :years OR (s.arrearYears IS NOT NULL AND s.arrearYears <> '')")
    List<Student> findByYearsOrHasArrears(@Param("years") List<Integer> years);

    @Query("SELECT s.regNo FROM Student s")
    List<String> findAllRegNos();

    @Query("SELECT s.sinNo FROM Student s")
    List<String> findAllSinNos();
}
