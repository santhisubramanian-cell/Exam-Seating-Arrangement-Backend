package com.examseat.service;

import com.examseat.dto.SeatingRequest;
import com.examseat.model.*;
import com.examseat.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SeatingService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private SeatAllocationRepository seatAllocationRepository;

    @Autowired
    private SeatingReportRepository seatingReportRepository;

    @Transactional(readOnly = true)
    public SeatingReport generateSeating(SeatingRequest request) {
        // 1. Fetch selected students including those with arrears
        List<Student> rawStudents = studentRepository.findByYearsOrHasArrears(request.getYears());
        List<Student> allStudents = rawStudents.stream()
                .filter(s -> {
                    if (request.getYears().contains(s.getYear())) {
                        return true;
                    }
                    if (s.getArrearYears() != null && !s.getArrearYears().isEmpty()) {
                        String[] parts = s.getArrearYears().split(",");
                        for (String p : parts) {
                            try {
                                if (request.getYears().contains(Integer.parseInt(p.trim()))) {
                                    return true;
                                }
                            } catch (NumberFormatException e) {
                                // ignore
                            }
                        }
                    }
                    return false;
                })
                .collect(Collectors.toList());

        // 2. Fetch selected rooms
        List<Room> rooms = roomRepository.findAllById(request.getRoomIds());

        // 3. Shuffle / Interleave students based on strategy
        List<Student> shuffled = mixStudents(allStudents, request.getStrategy());

        // 4. Fetch history to avoid duplicate seats
        List<SeatAllocation> allHistory = seatAllocationRepository.findAll();
        Map<String, Set<String>> prevSeats = new HashMap<>();
        for (Student s : allStudents) {
            prevSeats.put(s.getSinNo(), new HashSet<>());
        }
        for (SeatAllocation sa : allHistory) {
            String studentSin = sa.getStudent().getSinNo();
            if (prevSeats.containsKey(studentSin)) {
                prevSeats.get(studentSin).add(sa.getRoom().getCode() + "-" + sa.getSeatNo());
            }
        }

        // 5. Assign seats
        List<SeatAllocation> allocations = new ArrayList<>();
        int seatIdx = 0;

        SeatingReport report = new SeatingReport();
        report.setReportCode("RPT-" + System.currentTimeMillis());
        report.setExamName(request.getExamName());
        report.setExamDate(LocalDate.parse(request.getExamDate(), DateTimeFormatter.ISO_LOCAL_DATE));
        if (request.getExamTime() != null && !request.getExamTime().isEmpty()) {
            report.setExamTime(LocalTime.parse(request.getExamTime(), DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (request.getEndTime() != null && !request.getEndTime().isEmpty()) {
            report.setEndTime(LocalTime.parse(request.getEndTime(), DateTimeFormatter.ofPattern("HH:mm")));
        }
        report.setStrategy(request.getStrategy());
        report.setSubject(request.getSubject());

        for (Room room : rooms) {
            int capacity = room.getCapacity();
            String roomPrefix = room.getCode() + "-";

            for (int sn = 1; sn <= capacity && seatIdx < shuffled.size(); sn++) {
                Student student = shuffled.get(seatIdx);
                Set<String> usedSeats = prevSeats.getOrDefault(student.getSinNo(), Collections.emptySet());

                // Check if this student has used this seat before
                if (usedSeats.contains(roomPrefix + sn)) {
                    // Try to swap with someone later in the queue (up to 20 students look-ahead)
                    boolean swapped = false;
                    for (int si = seatIdx + 1; si < Math.min(seatIdx + 20, shuffled.size()); si++) {
                        Student other = shuffled.get(si);
                        Set<String> otherUsed = prevSeats.getOrDefault(other.getSinNo(), Collections.emptySet());
                        if (!otherUsed.contains(roomPrefix + sn)) {
                            // Swap students in the list
                            shuffled.set(seatIdx, other);
                            shuffled.set(si, student);
                            student = other; // Now allocating the other student
                            swapped = true;
                            break;
                        }
                    }
                }

                SeatAllocation allocation = SeatAllocation.builder()
                        .report(report)
                        .room(room)
                        .student(student)
                        .seatNo(sn)
                        .build();

                allocations.add(allocation);
                seatIdx++;
            }
        }

        report.setAllocations(allocations);
        report.setTotalSeated(allocations.size());
        return report;
    }

    private List<Student> mixStudents(List<Student> students, String strategy) {
        if (students == null || students.isEmpty()) return new ArrayList<>();

        if ("dept_mixed".equalsIgnoreCase(strategy)) {
            // Group by department
            Map<String, List<Student>> byDept = students.stream()
                    .collect(Collectors.groupingBy(s -> s.getDepartment() != null ? s.getDepartment().getCode() : "UNKNOWN"));

            // Shuffle each department group
            for (List<Student> deptStudents : byDept.values()) {
                Collections.shuffle(deptStudents);
            }

            // Interleave round-robin
            List<Student> interleaved = new ArrayList<>();
            List<List<Student>> deptLists = new ArrayList<>(byDept.values());
            int idx = 0;
            boolean hasMore = true;

            while (hasMore) {
                hasMore = false;
                for (List<Student> deptList : deptLists) {
                    if (idx < deptList.size()) {
                        interleaved.add(deptList.get(idx));
                        hasMore = true;
                    }
                }
                idx++;
            }
            return interleaved;
        } else if ("full_random".equalsIgnoreCase(strategy)) {
            List<Student> shuffled = new ArrayList<>(students);
            Collections.shuffle(shuffled, new Random(System.currentTimeMillis()));
            return shuffled;
        } else {
            // Default "all_mixed" (regular shuffle)
            List<Student> shuffled = new ArrayList<>(students);
            Collections.shuffle(shuffled);
            return shuffled;
        }
    }

    @Transactional
    public SeatingReport saveReport(SeatingReport report) {
        // Generate new report code if not exists
        if (report.getReportCode() == null || report.getReportCode().isEmpty()) {
            report.setReportCode("RPT-" + System.currentTimeMillis());
        }

        // Make sure bidirectional reference is correct
        if (report.getAllocations() != null) {
            for (SeatAllocation allocation : report.getAllocations()) {
                allocation.setReport(report);
            }
        }

        return seatingReportRepository.save(report);
    }
}
