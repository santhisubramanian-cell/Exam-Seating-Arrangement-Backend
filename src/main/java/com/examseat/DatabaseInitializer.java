package com.examseat;

import com.examseat.model.Admin;
import com.examseat.model.Department;
import com.examseat.model.Student;
import com.examseat.model.Subject;
import com.examseat.model.CollegeSettings;
import com.examseat.repository.AdminRepository;
import com.examseat.repository.DepartmentRepository;
import com.examseat.repository.StudentRepository;
import com.examseat.repository.SubjectRepository;
import com.examseat.repository.CollegeSettingsRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final AdminRepository adminRepository;
    private final CollegeSettingsRepository collegeSettingsRepository;
    private final DepartmentRepository departmentRepository;
    private final StudentRepository studentRepository;
    private final SubjectRepository subjectRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseInitializer(AdminRepository adminRepository, 
                               CollegeSettingsRepository collegeSettingsRepository,
                               DepartmentRepository departmentRepository,
                               StudentRepository studentRepository,
                               SubjectRepository subjectRepository,
                               PasswordEncoder passwordEncoder) {
        this.adminRepository = adminRepository;
        this.collegeSettingsRepository = collegeSettingsRepository;
        this.departmentRepository = departmentRepository;
        this.studentRepository = studentRepository;
        this.subjectRepository = subjectRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // Initialize or Reset default Admin password
        java.util.Optional<Admin> existingAdmin = adminRepository.findByUsername("admin");
        if (existingAdmin.isPresent()) {
            Admin admin = existingAdmin.get();
            admin.setPassword(passwordEncoder.encode("admin123"));
            adminRepository.save(admin);
            System.out.println(">>> Reset admin password to default: admin123");
        } else {
            Admin admin = Admin.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .email("admin@examseats.in")
                    .build();
            adminRepository.save(admin);
            System.out.println(">>> Initialized default admin credentials: admin / admin123");
        }

        // Initialize College Settings if none exists
        if (collegeSettingsRepository.count() == 0) {
            CollegeSettings settings = CollegeSettings.builder()
                    .name("Shanmugha College of Engineering")
                    .code("SCE001")
                    .address("Tiruchirappalli, Tamil Nadu, India")
                    .build();
            collegeSettingsRepository.save(settings);
            System.out.println(">>> Initialized default college settings");
        }

        // Initialize Departments if none exist
        if (departmentRepository.count() == 0) {
            String[][] depts = {
                {"CSE", "Computer Science & Engg"},
                {"IT", "Information Technology"},
                {"ECE", "Electronics & Communication"},
                {"MECH", "Mechanical Engineering"},
                {"AI&DS", "Artificial Intelligence & Data Science"},
                {"AGRI", "Agricultural Engineering"}
            };
            for (String[] d : depts) {
                Department dept = Department.builder()
                        .code(d[0])
                        .name(d[1])
                        .strength(0)
                        .build();
                departmentRepository.save(dept);
            }
            System.out.println(">>> Initialized default departments");
        }

        // Initialize Subjects if none exist
        if (subjectRepository.count() == 0) {
            String[][] subjs = {
                {"CS1101", "Python Programming", "AI&DS", "1"},
                {"CS2202", "Database Systems", "AI&DS", "2"},
                {"CS3451", "Machine Learning", "AI&DS", "3"},
                {"CS4404", "Deep Learning", "AI&DS", "4"},
                
                {"IT1101", "C Programming", "IT", "1"},
                {"IT2202", "Object Oriented Programming", "IT", "2"},
                {"IT3501", "Computer Networks", "IT", "3"},
                
                {"CS3301", "Data Structures", "CSE", "2"},
                {"ME3602", "Thermodynamics", "MECH", "2"},
                {"EC3402", "Digital Signal Processing", "ECE", "3"},
                {"AG3503", "Farm Machinery", "AGRI", "3"}
            };
            for (String[] s : subjs) {
                java.util.Optional<Department> dOpt = departmentRepository.findByCode(s[2]);
                if (dOpt.isPresent()) {
                    Subject subject = Subject.builder()
                            .code(s[0])
                            .name(s[1])
                            .department(dOpt.get())
                            .year(Integer.parseInt(s[3]))
                            .build();
                    subjectRepository.save(subject);
                }
            }
            System.out.println(">>> Initialized default subjects");
        }

        // Seeding of 50 Sample Students has been removed.
    }
}
