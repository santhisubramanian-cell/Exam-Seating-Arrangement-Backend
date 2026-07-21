package com.examseat.dto;

import lombok.Data;
import java.util.List;

@Data
public class SeatingRequest {
    private String examName;
    private String examDate; // in YYYY-MM-DD
    private String examTime; // in HH:mm
    private String endTime;  // in HH:mm
    private String subject;
    private List<Long> roomIds;
    private List<Integer> years;
    private String strategy;
}
