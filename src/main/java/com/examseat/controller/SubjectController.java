package com.examseat.controller;

import com.examseat.model.Subject;
import com.examseat.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    @Autowired
    private SubjectService subjectService;

    @GetMapping
    public ResponseEntity<?> getSubjects(
            @RequestParam(value = "deptCode", required = false) String deptCode,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        
        Page<Subject> subjectPage = subjectService.getSubjects(deptCode, search, page, size);
        return ResponseEntity.ok(subjectPage);
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllSubjects() {
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    @GetMapping("/dept/{deptCode}")
    public ResponseEntity<?> getSubjectsByDept(@PathVariable String deptCode) {
        return ResponseEntity.ok(subjectService.getSubjectsByDept(deptCode));
    }

    @PostMapping
    public ResponseEntity<?> addSubject(@RequestBody Subject subject) {
        try {
            Subject saved = subjectService.addSubject(subject);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", ex.getMessage()));
        }
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<?> deleteSubject(@PathVariable String code) {
        subjectService.deleteSubject(code);
        return ResponseEntity.ok(Map.of("message", "Subject deleted successfully"));
    }

    @DeleteMapping("/all")
    public ResponseEntity<?> deleteAllSubjects() {
        subjectService.deleteAllSubjects();
        return ResponseEntity.ok(Map.of("message", "All subjects deleted successfully"));
    }
}
