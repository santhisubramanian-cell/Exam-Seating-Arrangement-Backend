package com.examseat.service;

import com.examseat.model.Department;
import com.examseat.model.Subject;
import com.examseat.repository.DepartmentRepository;
import com.examseat.repository.SubjectRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class SubjectService {

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    public Page<Subject> getSubjects(String deptCode, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return subjectRepository.findWithFilters(deptCode, search, pageable);
    }

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public List<Subject> getSubjectsByDept(String deptCode) {
        return subjectRepository.findByDepartmentCode(deptCode);
    }

    @Transactional
    public Subject addSubject(Subject subject) {
        if (subjectRepository.existsById(subject.getCode())) {
            throw new IllegalArgumentException("A subject with code " + subject.getCode() + " already exists.");
        }

        // Link Department
        if (subject.getDepartment() != null && subject.getDepartment().getCode() != null) {
            String deptCode = subject.getDepartment().getCode();
            Department dept = departmentRepository.findByCode(deptCode)
                    .orElseThrow(() -> new IllegalArgumentException("Department code " + deptCode + " not found."));
            subject.setDepartment(dept);
        } else {
            throw new IllegalArgumentException("Department is required for a subject.");
        }

        return subjectRepository.save(subject);
    }

    @Transactional
    public void deleteSubject(String code) {
        subjectRepository.deleteById(code);
    }

    @Transactional
    public void deleteAllSubjects() {
        subjectRepository.deleteAll();
    }
}
