package com.finance.dashboard.config;

import com.finance.dashboard.entity.*;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.util.ReferenceNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Seeds essential data on application startup.
 * Seeded data:
 *  - One SUPER_ADMIN account (change the password immediately after first login)
 *  - One user per remaining role for demo/testing purposes
 *  - A handful of sample financial records
 *
 * Assumptions:
 *  - This runner is idempotent: it checks for existence before inserting.
 *  - Passwords are BCrypt-hashed at strength 12.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@Profile({"default", "dev"})
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FinancialRecordRepository recordRepository;
    private final PasswordEncoder passwordEncoder;
    private final ReferenceNumberGenerator refGen;

    @Override
    public void run(String... args) {
        seedUsers();
        seedFinancialRecords();
    }

    // ─── Users ────────────────────────────────────────────────────────────────

    private void seedUsers() {
        createUserIfAbsent("Super Admin",       "superadmin@finance.com",   "Admin@1234",   Role.SUPER_ADMIN,   "Executive");
        createUserIfAbsent("Admin User",         "admin@finance.com",        "Admin@1234",   Role.ADMIN,         "Operations");
        createUserIfAbsent("Finance Manager",    "manager@finance.com",      "Admin@1234",   Role.FINANCE_MANAGER, "Finance");
        createUserIfAbsent("Senior Analyst",     "analyst@finance.com",      "Admin@1234",   Role.ANALYST,       "Analytics");
        createUserIfAbsent("Accountant User",    "accountant@finance.com",   "Admin@1234",   Role.ACCOUNTANT,    "Accounts");
        createUserIfAbsent("Auditor User",       "auditor@finance.com",      "Admin@1234",   Role.AUDITOR,       "Compliance");
        createUserIfAbsent("Viewer User",        "viewer@finance.com",       "Admin@1234",   Role.VIEWER,        "Management");
        log.info("✅  User seeding complete.");
    }

    private void createUserIfAbsent(String name, String email, String password,
                                     Role role, String department) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(User.builder()
                    .fullName(name)
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .role(role)
                    .department(department)
                    .active(true)
                    .build());
            log.info("  Seeded user: {} ({})", email, role);
        }
    }

    // ─── Financial records ────────────────────────────────────────────────────

    private void seedFinancialRecords() {
        if (recordRepository.countByDeletedFalse() > 0) {
            log.info("✅  Financial records already exist — skipping seed.");
            return;
        }

        Long accountantId = userRepository.findByEmail("accountant@finance.com")
                .map(User::getId).orElse(1L);
        Long managerId = userRepository.findByEmail("manager@finance.com")
                .map(User::getId).orElse(1L);

        List<FinancialRecord> records = List.of(
            // Approved income records
            buildRecord("Software Licensing Revenue", new BigDecimal("250000.00"),
                    TransactionType.INCOME, "Revenue", LocalDate.now().minusDays(30),
                    TransactionStatus.APPROVED, accountantId, managerId, "Q1-REVENUE"),
            buildRecord("Consulting Services",        new BigDecimal("85000.00"),
                    TransactionType.INCOME, "Revenue", LocalDate.now().minusDays(25),
                    TransactionStatus.APPROVED, accountantId, managerId, "Q1-REVENUE"),
            buildRecord("Interest Income",            new BigDecimal("12500.00"),
                    TransactionType.INCOME, "Interest", LocalDate.now().minusDays(20),
                    TransactionStatus.APPROVED, accountantId, managerId, null),

            // Approved expense records
            buildRecord("Office Rent - March",        new BigDecimal("45000.00"),
                    TransactionType.EXPENSE, "Rent", LocalDate.now().minusDays(28),
                    TransactionStatus.APPROVED, accountantId, managerId, "FIXED-COST"),
            buildRecord("Employee Salaries - March",  new BigDecimal("180000.00"),
                    TransactionType.EXPENSE, "Salaries", LocalDate.now().minusDays(27),
                    TransactionStatus.APPROVED, accountantId, managerId, "FIXED-COST"),
            buildRecord("Cloud Infrastructure (AWS)", new BigDecimal("32000.00"),
                    TransactionType.EXPENSE, "Technology", LocalDate.now().minusDays(15),
                    TransactionStatus.APPROVED, accountantId, managerId, "TECH"),
            buildRecord("Marketing Campaign Q1",      new BigDecimal("55000.00"),
                    TransactionType.EXPENSE, "Marketing", LocalDate.now().minusDays(10),
                    TransactionStatus.APPROVED, accountantId, managerId, "MARKETING"),
            buildRecord("Office Supplies",            new BigDecimal("8500.00"),
                    TransactionType.EXPENSE, "Office", LocalDate.now().minusDays(5),
                    TransactionStatus.APPROVED, accountantId, managerId, null),

            // Pending records (awaiting approval)
            buildRecord("New Client Onboarding Fee",  new BigDecimal("15000.00"),
                    TransactionType.INCOME, "Revenue", LocalDate.now().minusDays(2),
                    TransactionStatus.PENDING, accountantId, null, null),
            buildRecord("Team Training Programme",    new BigDecimal("22000.00"),
                    TransactionType.EXPENSE, "Training", LocalDate.now().minusDays(1),
                    TransactionStatus.PENDING, accountantId, null, "HR"),
            buildRecord("Annual Software Licence",    new BigDecimal("18000.00"),
                    TransactionType.EXPENSE, "Technology", LocalDate.now(),
                    TransactionStatus.PENDING, accountantId, null, "TECH")
        );

        recordRepository.saveAll(records);
        log.info("✅  Seeded {} financial records.", records.size());
    }

    private FinancialRecord buildRecord(String notes, BigDecimal amount,
                                         TransactionType type, String category,
                                         LocalDate date, TransactionStatus status,
                                         Long createdBy, Long approvedBy, String tag) {
        return FinancialRecord.builder()
                .referenceNumber(refGen.generate())
                .amount(amount)
                .type(type)
                .category(category)
                .transactionDate(date)
                .notes(notes)
                .status(status)
                .createdBy(createdBy)
                .approvedBy(approvedBy)
                .approvedAt(approvedBy != null ? java.time.LocalDateTime.now() : null)
                .tag(tag)
                .build();
    }
}
