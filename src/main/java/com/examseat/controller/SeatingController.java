package com.examseat.controller;

import com.examseat.dto.SeatingRequest;
import com.examseat.model.SeatingReport;
import com.examseat.service.SeatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/seating")
public class SeatingController {

    @Autowired
    private SeatingService seatingService;

    @PostMapping("/generate")
    public ResponseEntity<?> generateSeating(@RequestBody SeatingRequest request) {
        try {
            SeatingReport report = seatingService.generateSeating(request);
            return ResponseEntity.ok(report);
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error generating seating: " + ex.getMessage()));
        }
    }
}
