package com.uniconnect.config;

import com.uniconnect.entity.Department;
import com.uniconnect.entity.Student;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.StudentRepository;
import com.uniconnect.service.SlotMaintenanceService;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the 12 departments at startup, then makes sure each has future appointment slots.
 * Safe to run on every start: a department is inserted only when its code is missing, blank detail fields
 * are filled in, and only missing slots are added.
 *
 * The location and email values are DEMO data on the reserved ".example" domain. Replace them with your
 * campus's real details before students use the app.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final List<DepartmentSeed> DEPARTMENTS = List.of(
            new DepartmentSeed("academic-advising", "Academic Advising", "Academic",
                    "Course planning, credit questions, and academic pathways.",
                    "Academic Block A, Room 204", "academic-advising@uniconnect.example"),
            new DepartmentSeed("financial-aid", "Financial Aid", "Financial",
                    "Fee payment plans, scholarships, and emergency funds.",
                    "Administration Building, Room 110", "financial-aid@uniconnect.example"),
            new DepartmentSeed("counseling-services", "Counseling Services", "Wellbeing",
                    "Confidential support for stress, anxiety, and wellbeing.",
                    "Student Wellness Centre, Room 3", "counseling@uniconnect.example"),
            new DepartmentSeed("housing-accommodation", "Housing & Accommodation", "Campus Life",
                    "Hostel rooms, room changes, and living conditions.",
                    "Hostel Office, Ground Floor", "housing@uniconnect.example"),
            new DepartmentSeed("food-services", "Food Services", "Campus Life",
                    "Mess quality, hygiene concerns, and meal plans.",
                    "Central Mess Office", "food-services@uniconnect.example"),
            new DepartmentSeed("accessibility-services", "Accessibility Services", "Access & Inclusion",
                    "Support for physical, sensory, and learning access needs.",
                    "Student Services Building, Room 12", "accessibility@uniconnect.example"),
            new DepartmentSeed("career-development", "Career Development", "Career",
                    "Internships, résumé reviews, and placement preparation.",
                    "Placement Cell, Block C", "careers@uniconnect.example"),
            new DepartmentSeed("student-welfare", "Student Welfare", "Wellbeing",
                    "Campus life, conflicts, and general student wellbeing.",
                    "Student Services Building, Room 20", "welfare@uniconnect.example"),
            new DepartmentSeed("student-health", "Student Health", "Health",
                    "Campus clinic visits and health referrals.",
                    "Campus Health Clinic", "health@uniconnect.example"),
            new DepartmentSeed("international-support", "International Student Support", "International",
                    "Visa paperwork, orientation, and settling-in help.",
                    "International Office, Block B", "international@uniconnect.example"),
            new DepartmentSeed("library-learning", "Library & Learning Support", "Learning",
                    "Study spaces, research help, and learning resources.",
                    "Central Library, First Floor", "library@uniconnect.example"),
            new DepartmentSeed("campus-tech", "Campus Technology", "Technology",
                    "Wi-Fi, student portal access, and laptop support.",
                    "IT Help Desk, Block D", "it-helpdesk@uniconnect.example"));

    /**
     * Demo accounts for one-click sign-in. Their password is public (it is in the project brief), so they
     * must never exist on a real deployment. Set SEED_DEMO_STUDENTS=false there.
     */
    private static final List<DemoStudent> DEMO_STUDENTS = List.of(
            new DemoStudent("STU2026001", "Aarav Sharma", "aarav.sharma@university.edu", "Demo@1234",
                    "B.Tech Computer Science", 3),
            new DemoStudent("STU2026002", "Meera Nair", "meera.nair@university.edu", "Demo@1234",
                    "B.E. Electronics & Communication", 2));

    /** Departments that handle health and emotional-wellbeing matters. Only these may see clinical context bullets. */
    private static final Set<String> CLINICAL_DEPARTMENT_CODES = Set.of("counseling-services", "student-health");

    private final DepartmentRepository departmentRepository;
    private final SlotMaintenanceService slotMaintenanceService;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedDemoStudents;

    public DataSeeder(DepartmentRepository departmentRepository, SlotMaintenanceService slotMaintenanceService,
                      StudentRepository studentRepository, PasswordEncoder passwordEncoder,
                      @Value("${app.seed.demo-students:true}") boolean seedDemoStudents) {
        this.departmentRepository = departmentRepository;
        this.slotMaintenanceService = slotMaintenanceService;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedDemoStudents = seedDemoStudents;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int departmentsCreated = 0;

        for (DepartmentSeed seed : DEPARTMENTS) {
            Department department = departmentRepository.findByCode(seed.code()).orElse(null);
            if (department == null) {
                department = new Department();
                department.setCode(seed.code());
                department.setName(seed.name());
                department.setDescription(seed.description());
                departmentsCreated++;
            }
            // Fill details only when blank, so values edited by hand in the database are kept.
            if (department.getCategory() == null) {
                department.setCategory(seed.category());
            }
            if (department.getLocation() == null) {
                department.setLocation(seed.location());
            }
            if (department.getContactEmail() == null) {
                department.setContactEmail(seed.contactEmail());
            }
            // Privacy default: a clinical department is always marked clinical. The seed never turns it off.
            if (CLINICAL_DEPARTMENT_CODES.contains(seed.code())) {
                department.setClinical(true);
            }
            departmentRepository.save(department);
        }

        int slotsCreated = slotMaintenanceService.ensureFutureSlots();
        int studentsCreated = seedDemoStudents ? seedDemoStudents() : 0;
        log.info("Seed complete: {} new departments, {} new appointment slots, {} new demo students.",
                departmentsCreated, slotsCreated, studentsCreated);
    }

    /** Adds each demo student only if their Student ID and email are both unused. Never changes an existing account. */
    private int seedDemoStudents() {
        int created = 0;
        for (DemoStudent demo : DEMO_STUDENTS) {
            if (studentRepository.existsByStudentCodeIgnoreCase(demo.studentId())
                    || studentRepository.existsByEmailIgnoreCase(demo.email())) {
                continue;
            }
            Student student = new Student();
            student.setStudentCode(demo.studentId());
            student.setFullName(demo.name());
            student.setEmail(demo.email());
            student.setProgram(demo.program());
            student.setYearOfStudy(demo.year());
            student.setPasswordHash(passwordEncoder.encode(demo.password()));
            studentRepository.save(student);
            created++;
        }
        return created;
    }

    private record DemoStudent(String studentId, String name, String email, String password, String program, int year) {
    }

    private record DepartmentSeed(String code, String name, String category, String description,
                                  String location, String contactEmail) {
    }
}
