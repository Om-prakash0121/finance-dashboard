package com.finance.dashboard.config;

import com.finance.dashboard.entity.FinancialRecord;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.enums.Role;
import com.finance.dashboard.enums.TransactionType;
import com.finance.dashboard.enums.UserStatus;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Seeds the database with initial users and sample financial records
 * so the API is immediately usable after startup without any setup.
 *
 * Credentials (all passwords are "password123"):
 *   admin@finance.com   → ADMIN
 *   analyst@finance.com → ANALYST
 *   viewer@finance.com  → VIEWER
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FinancialRecordRepository recordRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) return; // idempotent

        String encodedPassword = passwordEncoder.encode("password123");

        User admin = userRepository.save(User.builder()
                .fullName("Alice Admin")
                .email("admin@finance.com")
                .password(encodedPassword)
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build());

        User analyst = userRepository.save(User.builder()
                .fullName("Bob Analyst")
                .email("analyst@finance.com")
                .password(encodedPassword)
                .role(Role.ANALYST)
                .status(UserStatus.ACTIVE)
                .build());

        userRepository.save(User.builder()
                .fullName("Carol Viewer")
                .email("viewer@finance.com")
                .password(encodedPassword)
                .role(Role.VIEWER)
                .status(UserStatus.ACTIVE)
                .build());

        // Seed financial records across the last 6 months
        LocalDate today = LocalDate.now();
        seedRecord(admin, new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",      today.minusMonths(5));
        seedRecord(admin, new BigDecimal("120.00"),  TransactionType.EXPENSE, "Utilities",  today.minusMonths(5));
        seedRecord(admin, new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",      today.minusMonths(4));
        seedRecord(admin, new BigDecimal("350.00"),  TransactionType.EXPENSE, "Groceries",  today.minusMonths(4));
        seedRecord(admin, new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",      today.minusMonths(3));
        seedRecord(admin, new BigDecimal("800.00"),  TransactionType.EXPENSE, "Rent",       today.minusMonths(3));
        seedRecord(admin, new BigDecimal("200.00"),  TransactionType.INCOME, "Freelance",   today.minusMonths(3));
        seedRecord(admin, new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",      today.minusMonths(2));
        seedRecord(admin, new BigDecimal("450.00"),  TransactionType.EXPENSE, "Groceries",  today.minusMonths(2));
        seedRecord(admin, new BigDecimal("60.00"),   TransactionType.EXPENSE, "Utilities",  today.minusMonths(2));
        seedRecord(analyst,new BigDecimal("1500.00"),TransactionType.INCOME, "Consulting",  today.minusMonths(1));
        seedRecord(analyst,new BigDecimal("300.00"), TransactionType.EXPENSE, "Transport",  today.minusMonths(1));
        seedRecord(admin, new BigDecimal("5000.00"), TransactionType.INCOME, "Salary",      today.minusMonths(1));
        seedRecord(admin, new BigDecimal("200.00"),  TransactionType.EXPENSE, "Dining",     today.minusDays(10));
        seedRecord(admin, new BigDecimal("99.00"),   TransactionType.EXPENSE, "Subscriptions", today.minusDays(5));

        log.info("✅ Database seeded — 3 users and 15 financial records created.");
        log.info("   admin@finance.com   / password123  (ADMIN)");
        log.info("   analyst@finance.com / password123  (ANALYST)");
        log.info("   viewer@finance.com  / password123  (VIEWER)");
    }

    private void seedRecord(User creator, BigDecimal amount, TransactionType type,
                            String category, LocalDate date) {
        recordRepository.save(FinancialRecord.builder()
                .amount(amount)
                .type(type)
                .category(category)
                .date(date)
                .notes("Seeded record")
                .createdBy(creator)
                .build());
    }
}
