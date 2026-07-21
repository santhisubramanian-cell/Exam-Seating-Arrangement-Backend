package com.examseat.controller;

import com.examseat.model.CollegeSettings;
import com.examseat.repository.CollegeSettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/settings/college")
public class SettingsController {

    @Autowired
    private CollegeSettingsRepository collegeSettingsRepository;

    @GetMapping
    public ResponseEntity<?> getCollegeInfo() {
        List<CollegeSettings> allSettings = collegeSettingsRepository.findAll();
        if (!allSettings.isEmpty()) {
            return ResponseEntity.ok(allSettings.get(0));
        }
        // Fallback default
        CollegeSettings defaultSettings = CollegeSettings.builder()
                .name("Sri Shanmugha College of Engineering")
                .code("SCE001")
                .address("Salem, Tamil Nadu, India")
                .build();
        return ResponseEntity.ok(collegeSettingsRepository.save(defaultSettings));
    }

    @PostMapping
    public ResponseEntity<?> saveCollegeInfo(@RequestBody CollegeSettings newSettings) {
        List<CollegeSettings> allSettings = collegeSettingsRepository.findAll();
        if (!allSettings.isEmpty()) {
            CollegeSettings current = allSettings.get(0);
            current.setName(newSettings.getName());
            current.setCode(newSettings.getCode());
            current.setAddress(newSettings.getAddress());
            return ResponseEntity.ok(collegeSettingsRepository.save(current));
        } else {
            return ResponseEntity.ok(collegeSettingsRepository.save(newSettings));
        }
    }
}
