package com.examseat.controller;

import com.examseat.model.SeatingReport;
import com.examseat.repository.SeatingReportRepository;
import com.examseat.service.SeatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private SeatingReportRepository seatingReportRepository;

    @Autowired
    private SeatingService seatingService;

    @GetMapping
    public ResponseEntity<List<SeatingReport>> getAllReports() {
        return ResponseEntity.ok(seatingReportRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getReportById(@PathVariable("id") Long id) {
        Optional<SeatingReport> report = seatingReportRepository.findById(id);
        if (report.isPresent()) {
            return ResponseEntity.ok(report.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Report not found"));
    }

    @PostMapping
    public ResponseEntity<?> saveReport(@RequestBody SeatingReport report) {
        try {
            SeatingReport saved = seatingService.saveReport(report);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error saving report: " + ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteReport(@PathVariable("id") Long id) {
        if (seatingReportRepository.existsById(id)) {
            seatingReportRepository.deleteById(id);
            return ResponseEntity.ok(Map.of("message", "Report deleted successfully"));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Report not found"));
    }

    @DeleteMapping("/all")
    public ResponseEntity<?> clearAllReports() {
        seatingReportRepository.deleteAll();
        return ResponseEntity.ok(Map.of("message", "All reports deleted successfully"));
    }
}
