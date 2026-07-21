package com.examseat.service;

import com.examseat.model.Department;
import com.examseat.model.Student;
import com.examseat.repository.DepartmentRepository;
import com.examseat.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class StudentService {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    public Page<Student> getStudents(Integer year, String deptCode, String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return studentRepository.findWithFilters(year, deptCode, search, pageable);
    }

    public List<Student> getAllStudents() {
        return studentRepository.findAll();
    }

    @Transactional
    public Student addStudent(Student student) {
        if (studentRepository.existsBySinNo(student.getSinNo())) {
            throw new IllegalArgumentException("A student with SIN No " + student.getSinNo() + " already exists.");
        }
        if (studentRepository.existsByRegNo(student.getRegNo())) {
            throw new IllegalArgumentException("A student with Reg No " + student.getRegNo() + " already exists.");
        }

        // Validate and link Department
        if (student.getDepartment() != null && student.getDepartment().getCode() != null) {
            String deptCode = student.getDepartment().getCode().trim().toUpperCase();
            Department dept = departmentRepository.findByCode(deptCode)
                    .orElseGet(() -> {
                        Department newDept = Department.builder()
                                .code(deptCode)
                                .name(deptCode + " Department")
                                .strength(0)
                                .build();
                        return departmentRepository.save(newDept);
                    });
            student.setDepartment(dept);
            dept.setStrength(dept.getStrength() + 1);
            departmentRepository.save(dept);
        }

        return studentRepository.save(student);
    }

    @Transactional
    public java.util.Map<String, Object> importStudents(MultipartFile file) throws Exception {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("Invalid file name");
        }

        if (filename.toLowerCase().endsWith(".xlsx") || filename.toLowerCase().endsWith(".xls")) {
            return importFromExcel(file);
        } else {
            return importFromCSV(file);
        }
    }

    private java.util.Map<String, Object> importFromExcel(MultipartFile file) throws Exception {
        int successCount = 0;
        int totalCount = 0;
        List<String> errorsList = new ArrayList<>();

        try (org.apache.poi.ss.usermodel.Workbook workbook = org.apache.poi.ss.usermodel.WorkbookFactory.create(file.getInputStream())) {
            int numSheets = workbook.getNumberOfSheets();
            if (numSheets == 0) {
                return java.util.Map.of("total", 0, "success", 0, "failed", 0, "errors", List.of("Excel workbook contains no sheets."));
            }

            // Load existing db records into sets for O(1) in-memory checks to prevent 10,000+ db queries
            java.util.Set<String> dbRegNos = new java.util.HashSet<>(studentRepository.findAllRegNos());
            java.util.Set<String> dbSinNos = new java.util.HashSet<>(studentRepository.findAllSinNos());

            // Load departments into cache
            java.util.Map<String, Department> deptCache = new java.util.HashMap<>();
            for (Department d : departmentRepository.findAll()) {
                deptCache.put(d.getCode().toUpperCase(), d);
            }

            List<Student> studentsToSave = new ArrayList<>();
            java.util.Set<String> processedRegNos = new java.util.HashSet<>();
            java.util.Set<String> processedSinNos = new java.util.HashSet<>();
            boolean processedAtLeastOneSheet = false;

            for (int sIdx = 0; sIdx < numSheets; sIdx++) {
                org.apache.poi.ss.usermodel.Sheet sheet = workbook.getSheetAt(sIdx);
                if (sheet.getPhysicalNumberOfRows() == 0) continue;

                // Read header row (row 0)
                org.apache.poi.ss.usermodel.Row headerRow = sheet.getRow(0);
                if (headerRow == null) continue;

                int rollIdx = -1, yearIdx = -1, regIdx = -1, nameIdx = -1, genderIdx = -1, deptIdx = -1;
                for (int c = 0; c < headerRow.getLastCellNum(); c++) {
                    org.apache.poi.ss.usermodel.Cell cell = headerRow.getCell(c);
                    if (cell == null) continue;
                    String header = getCellValueAsString(cell).trim().toLowerCase();
                    if (header.contains("roll") || header.contains("sin") || header.equals("s.no") || header.equals("sno")) {
                        if (header.contains("roll") || header.contains("sin")) {
                            rollIdx = c;
                        } else if (rollIdx == -1 && (header.equals("s.no") || header.equals("sno"))) {
                            rollIdx = c;
                        }
                    } else if (header.contains("year") || header.contains("yr") || header.contains("sem") || header.equals("y")) {
                        yearIdx = c;
                    } else if (header.contains("reg") || header.contains("register") || header.contains("id")) {
                        regIdx = c;
                    } else if (header.contains("name") || header.contains("student") || header.contains("candidate")) {
                        nameIdx = c;
                    } else if (header.contains("gender") || header.contains("sex") || header.contains("male") || header.contains("female")) {
                        genderIdx = c;
                    } else if (header.contains("department") || header.contains("dept") || header.contains("branch") || header.contains("stream") || header.contains("course")) {
                        deptIdx = c;
                    }
                }

                // Verify critical columns: Roll/SIN No, Registration Number, and Name are absolutely required.
                if (rollIdx == -1 || regIdx == -1 || nameIdx == -1) {
                    System.out.println(">>> Skip Sheet '" + sheet.getSheetName() + "' due to missing headers: rollIdx=" + rollIdx + ", regIdx=" + regIdx + ", nameIdx=" + nameIdx);
                    errorsList.add("Skip Sheet '" + sheet.getSheetName() + "' due to missing critical columns: Roll/SIN No, Registration/Register No, or Student Name.");
                    continue;
                }

                processedAtLeastOneSheet = true;
                for (org.apache.poi.ss.usermodel.Row row : sheet) {
                    if (row.getRowNum() == 0) continue; // skip header row

                    totalCount++;
                    int displayRow = row.getRowNum() + 1;
                    String sheetName = sheet.getSheetName();

                    try {
                        String sinNo = getCellValueAsString(row.getCell(rollIdx)).trim();
                        String yearStr = yearIdx != -1 && row.getCell(yearIdx) != null ? getCellValueAsString(row.getCell(yearIdx)).trim() : "";
                        String regNo = getCellValueAsString(row.getCell(regIdx)).trim();
                        String name = getCellValueAsString(row.getCell(nameIdx)).trim();
                        String gender = genderIdx != -1 && row.getCell(genderIdx) != null ? getCellValueAsString(row.getCell(genderIdx)).trim() : "Male";
                        String deptName = deptIdx != -1 && row.getCell(deptIdx) != null ? getCellValueAsString(row.getCell(deptIdx)).trim() : "";

                        // Fallback parsing from sheet name if empty
                        if (deptName.isEmpty()) {
                            deptName = sheetName;
                        }
                        if (yearStr.isEmpty()) {
                            yearStr = sheetName;
                        }

                        System.out.println(">>> Excel Sheet '" + sheetName + "', Row " + displayRow + ": Parsed values -> Roll=" + sinNo + ", Reg=" + regNo + ", Name=" + name + ", Year=" + yearStr + ", Dept=" + deptName);

                        // Row validations
                        if (sinNo.isEmpty() || regNo.isEmpty() || name.isEmpty() || yearStr.isEmpty() || deptName.isEmpty()) {
                            System.out.println(">>> Skip Row " + displayRow + ": Missing required fields.");
                            errorsList.add("Sheet '" + sheetName + "', Row " + displayRow + ": Missing required fields.");
                            continue;
                        }

                        int year = parseYear(yearStr);
                        String deptCode = getDeptCodeFromName(deptName);

                        // Prevent duplicates in the uploaded sheet
                        if (processedRegNos.contains(regNo) || processedSinNos.contains(sinNo)) {
                            System.out.println(">>> Skip Row " + displayRow + ": Duplicate inside file.");
                            errorsList.add("Sheet '" + sheetName + "', Row " + displayRow + ": Duplicate entry in file.");
                            continue;
                        }

                        // Prevent duplicates against database records
                        if (dbRegNos.contains(regNo)) {
                            System.out.println(">>> Skip Row " + displayRow + ": RegNo " + regNo + " exists in DB.");
                            errorsList.add("Sheet '" + sheetName + "', Row " + displayRow + ": Registration Number '" + regNo + "' already exists in database.");
                            continue;
                        }
                        if (dbSinNos.contains(sinNo)) {
                            System.out.println(">>> Skip Row " + displayRow + ": RollNo " + sinNo + " exists in DB.");
                            errorsList.add("Sheet '" + sheetName + "', Row " + displayRow + ": Roll Number '" + sinNo + "' already exists in database.");
                            continue;
                        }

                        processedRegNos.add(regNo);
                        processedSinNos.add(sinNo);

                        // Resolve Department
                        final String finalDeptCode = deptCode.toUpperCase();
                        final String finalDeptName = deptName;
                        Department dept = deptCache.get(finalDeptCode);
                        if (dept == null) {
                            dept = departmentRepository.findByCode(finalDeptCode)
                                    .orElseGet(() -> {
                                        Department newDept = Department.builder()
                                                .code(finalDeptCode)
                                                .name(finalDeptName)
                                                .strength(0)
                                                .build();
                                        return departmentRepository.save(newDept);
                                    });
                            deptCache.put(finalDeptCode, dept);
                        }

                        Student s = Student.builder()
                                .regNo(regNo)
                                .name(name)
                                .sinNo(sinNo)
                                .gender(gender)
                                .year(year)
                                .department(dept)
                                .build();

                        studentsToSave.add(s);
                        successCount++;
                        System.out.println(">>> Successfully added Row " + displayRow + " to batch.");
                    } catch (Exception rowEx) {
                        System.out.println(">>> Error parsing Row " + displayRow + ": " + rowEx.getMessage());
                        errorsList.add("Sheet '" + sheetName + "', Row " + displayRow + ": Error parsing row values: " + rowEx.getMessage());
                    }
                }
            }

            if (!processedAtLeastOneSheet) {
                throw new IllegalArgumentException("No sheet in the Excel file matched the required headers (Roll Number, Year, Registration Number, Student Name, Department).");
            }

            if (!studentsToSave.isEmpty()) {
                studentRepository.saveAll(studentsToSave);
                
                // Batch recalculate department strengths
                List<Department> allDepts = departmentRepository.findAll();
                for (Department d : allDepts) {
                    long strength = studentRepository.countByDepartment(d);
                    d.setStrength((int) strength);
                }
                departmentRepository.saveAll(allDepts);
            }
        }

        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", totalCount);
        result.put("success", successCount);
        result.put("failed", errorsList.size());
        result.put("errors", errorsList);
        return result;
    }

    private java.util.Map<String, Object> importFromCSV(MultipartFile file) throws Exception {
        int successCount = 0;
        int totalCount = 0;
        List<String> errorsList = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean isHeader = true;
            int rollIdx = -1, yearIdx = -1, regIdx = -1, nameIdx = -1, genderIdx = -1, deptIdx = -1;
            List<Student> studentsToSave = new ArrayList<>();
            
            // Load existing db records into sets for O(1) check
            java.util.Set<String> dbRegNos = new java.util.HashSet<>(studentRepository.findAllRegNos());
            java.util.Set<String> dbSinNos = new java.util.HashSet<>(studentRepository.findAllSinNos());

            // Load departments into cache
            java.util.Map<String, Department> deptCache = new java.util.HashMap<>();
            for (Department d : departmentRepository.findAll()) {
                deptCache.put(d.getCode().toUpperCase(), d);
            }

            java.util.Set<String> processedRegNos = new java.util.HashSet<>();
            java.util.Set<String> processedSinNos = new java.util.HashSet<>();

            int r = 0;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                r++;

                if (isHeader) {
                    isHeader = false;
                    String[] headers = line.split(",(?=([^\"]*\"[^\"]*\")*[^\"]*$)");
                    for (int c = 0; c < headers.length; c++) {
                        String header = cleanCsvField(headers[c]).toLowerCase();
                        if (header.contains("roll number") || header.contains("roll no") || header.contains("roll_number") || header.contains("sin")) {
                            rollIdx = c;
                        } else if (header.equals("year") || header.contains("yr")) {
                            yearIdx = c;
                        } else if (header.contains("registration number") || header.contains("reg no") || header.contains("reg_no") || header.contains("registration_number")) {
                            regIdx = c;
                        } else if (header.contains("student name") || header.equals("name") || header.contains("student_name")) {
                            nameIdx = c;
                        } else if (header.equals("gender") || header.contains("sex")) {
                            genderIdx = c;
                        } else if (header.contains("department") || header.equals("dept")) {
                            deptIdx = c;
                        }
                    }

                    // Fallback to legacy index map if headers couldn't be auto-detected
                    if (rollIdx == -1 || yearIdx == -1 || regIdx == -1 || nameIdx == -1 || deptIdx == -1) {
                        rollIdx = 1;
                        yearIdx = 2;
                        regIdx = 3;
                        nameIdx = 4;
                        genderIdx = 5;
                        deptIdx = 6;
                    }
                    continue;
                }

                totalCount++;
                String[] cols = line.split(",(?=([^\"]*\"[^\"]*\")*[^\"]*$)");
                if (cols.length <= Math.max(rollIdx, Math.max(yearIdx, Math.max(regIdx, Math.max(nameIdx, deptIdx))))) {
                    errorsList.add("Row " + r + ": Missing column fields matching headers.");
                    continue;
                }

                try {
                    String sinNo = cleanCsvField(cols[rollIdx]);
                    String yearStr = cleanCsvField(cols[yearIdx]);
                    String regNo = cleanCsvField(cols[regIdx]);
                    String name = cleanCsvField(cols[nameIdx]);
                    String gender = genderIdx != -1 && genderIdx < cols.length ? cleanCsvField(cols[genderIdx]) : "Male";
                    String deptName = cleanCsvField(cols[deptIdx]);

                    if (sinNo.isEmpty() || regNo.isEmpty() || name.isEmpty() || yearStr.isEmpty() || deptName.isEmpty()) {
                        errorsList.add("Row " + r + ": Missing required fields.");
                        continue;
                    }

                    int year = parseYear(yearStr);
                    String deptCode = getDeptCodeFromName(deptName);

                    // Prevent duplicate entries in the same sheet
                    if (processedRegNos.contains(regNo) || processedSinNos.contains(sinNo)) {
                        errorsList.add("Row " + r + ": Duplicate entry inside file.");
                        continue;
                    }

                    // Prevent duplicate entries against database
                    if (dbRegNos.contains(regNo)) {
                        errorsList.add("Row " + r + ": Registration Number '" + regNo + "' already exists in database.");
                        continue;
                    }
                    if (dbSinNos.contains(sinNo)) {
                        errorsList.add("Row " + r + ": Roll Number '" + sinNo + "' already exists in database.");
                        continue;
                    }

                    processedRegNos.add(regNo);
                    processedSinNos.add(sinNo);

                    // Fetch or save department with caching to prevent deadlocks
                    final String finalDeptCode = deptCode.toUpperCase();
                    final String finalDeptName = deptName;
                    Department dept = deptCache.get(finalDeptCode);
                    if (dept == null) {
                        dept = departmentRepository.findByCode(finalDeptCode)
                                .orElseGet(() -> {
                                    Department newDept = Department.builder()
                                            .code(finalDeptCode)
                                            .name(finalDeptName)
                                            .strength(0)
                                            .build();
                                    return departmentRepository.save(newDept);
                                });
                        deptCache.put(finalDeptCode, dept);
                    }

                    Student s = Student.builder()
                            .regNo(regNo)
                            .name(name)
                            .sinNo(sinNo)
                            .gender(gender)
                            .year(year)
                            .department(dept)
                            .build();

                    studentsToSave.add(s);
                    successCount++;
                } catch (Exception rowEx) {
                    errorsList.add("Row " + r + ": Error parsing row values: " + rowEx.getMessage());
                }
            }

            if (!studentsToSave.isEmpty()) {
                studentRepository.saveAll(studentsToSave);
                
                // Batch recalculate department strengths
                List<Department> allDepts = departmentRepository.findAll();
                for (Department d : allDepts) {
                    long strength = studentRepository.countByDepartment(d);
                    d.setStrength((int) strength);
                }
                departmentRepository.saveAll(allDepts);
            }
        }

        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", totalCount);
        result.put("success", successCount);
        result.put("failed", errorsList.size());
        result.put("errors", errorsList);
        return result;
    }

    private String getCellValueAsString(org.apache.poi.ss.usermodel.Cell cell) {
        if (cell == null) return "";
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC) {
            if (org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                return cell.getDateCellValue().toString();
            }
            return org.apache.poi.ss.util.NumberToTextConverter.toText(cell.getNumericCellValue()).trim();
        }
        org.apache.poi.ss.usermodel.DataFormatter formatter = new org.apache.poi.ss.usermodel.DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private int parseYear(String yearStr) {
        yearStr = yearStr.trim().toUpperCase();
        if (yearStr.contains("4") || yearStr.contains("IV") || yearStr.contains("4TH")) return 4;
        if (yearStr.contains("3") || yearStr.contains("III") || yearStr.contains("3RD")) return 3;
        if (yearStr.contains("2") || yearStr.contains("II") || yearStr.contains("2ND")) return 2;
        if (yearStr.contains("1") || yearStr.contains("I") || yearStr.contains("1ST")) return 1;
        try {
            return Integer.parseInt(yearStr);
        } catch (NumberFormatException e) {
            return 1; // fallback default
        }
    }

    private String getDeptCodeFromName(String name) {
        if (name == null || name.trim().isEmpty()) return "GEN";
        name = name.toUpperCase().trim();
        if (name.contains("BIOMEDICAL") || name.contains("BME")) return "BME";
        if (name.contains("COMPUTER SCIENCE") || name.contains("COMP. SCI") || name.contains("CSE")) return "CSE";
        if (name.contains("INFORMATION TECHNOLOGY") || name.contains("IT")) return "IT";
        if (name.contains("ELECTRONICS") || name.contains("COMMUNICATION") || name.contains("ECE")) return "ECE";
        if (name.contains("MECHANICAL") || name.contains("MECH")) return "MECH";
        if (name.contains("ARTIFICIAL") || name.contains("DATA SCIENCE") || name.contains("AIDS") || name.contains("AI&DS") || name.contains("AI-DS")) return "AI&DS";
        if (name.contains("AGRICULTURE") || name.contains("AGRICULTURAL") || name.contains("AGRI")) return "AGRI";
        
        String clean = name.replaceAll("B\\.E\\.\\s*-\\s*", "").replaceAll("B\\.TECH\\.\\s*-\\s*", "").trim();
        StringBuilder sb = new StringBuilder();
        for (char c : clean.toCharArray()) {
            if (Character.isUpperCase(c)) sb.append(c);
        }
        return sb.length() > 1 ? sb.toString() : (clean.length() >= 4 ? clean.substring(0, 4) : "GEN");
    }

    private String cleanCsvField(String field) {
        if (field == null) return "";
        field = field.trim();
        if (field.startsWith("\"") && field.endsWith("\"")) {
            field = field.substring(1, field.length() - 1);
        }
        return field.trim();
    }

    @Transactional
    public void deleteStudent(Long id) {
        Optional<Student> studentOpt = studentRepository.findById(id);
        if (studentOpt.isPresent()) {
            Student s = studentOpt.get();
            Department dept = s.getDepartment();
            if (dept != null && dept.getStrength() > 0) {
                dept.setStrength(dept.getStrength() - 1);
                departmentRepository.save(dept);
            }
            studentRepository.delete(s);
        }
    }

    @Transactional
    public void clearAllStudents() {
        studentRepository.deleteAll();
        // Reset all department strengths to 0
        List<Department> depts = departmentRepository.findAll();
        for (Department d : depts) {
            d.setStrength(0);
        }
        departmentRepository.saveAll(depts);
    }
}
