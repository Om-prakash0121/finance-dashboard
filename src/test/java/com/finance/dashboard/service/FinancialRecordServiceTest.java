package com.finance.dashboard.service;

import com.finance.dashboard.dto.request.FinancialRecordRequest;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.entity.FinancialRecord;
import com.finance.dashboard.entity.User;
import com.finance.dashboard.enums.Role;
import com.finance.dashboard.enums.TransactionType;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.impl.FinancialRecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinancialRecordService Tests")
class FinancialRecordServiceTest {

    @Mock private FinancialRecordRepository recordRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private FinancialRecordServiceImpl recordService;

    private User adminUser;
    private FinancialRecord sampleRecord;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L).fullName("Alice Admin")
                .email("alice@test.com").role(Role.ADMIN)
                .build();

        sampleRecord = FinancialRecord.builder()
                .id(10L)
                .amount(new BigDecimal("500.00"))
                .type(TransactionType.INCOME)
                .category("Salary")
                .date(LocalDate.now())
                .notes("Monthly salary")
                .createdBy(adminUser)
                .deleted(false)
                .build();
    }

    // ── createRecord ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("createRecord: should persist and return the record")
    void createRecord_success() {
        FinancialRecordRequest request = buildRequest(new BigDecimal("500.00"),
                TransactionType.INCOME, "Salary", LocalDate.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(recordRepository.save(any())).thenReturn(sampleRecord);

        FinancialRecordResponse result = recordService.createRecord(request, 1L);

        assertThat(result.getAmount()).isEqualByComparingTo("500.00");
        assertThat(result.getCategory()).isEqualTo("Salary");
        assertThat(result.getType()).isEqualTo(TransactionType.INCOME);
        verify(recordRepository).save(any(FinancialRecord.class));
    }

    @Test
    @DisplayName("createRecord: should throw ResourceNotFoundException if user not found")
    void createRecord_userNotFound() {
        FinancialRecordRequest request = buildRequest(new BigDecimal("100.00"),
                TransactionType.EXPENSE, "Food", LocalDate.now());

        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recordService.createRecord(request, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── getRecordById ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("getRecordById: should return record when active")
    void getRecordById_found() {
        when(recordRepository.findByIdAndDeletedFalse(10L)).thenReturn(Optional.of(sampleRecord));

        FinancialRecordResponse result = recordService.getRecordById(10L);

        assertThat(result.getId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("getRecordById: should throw when record is soft-deleted or not found")
    void getRecordById_notFound() {
        when(recordRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recordService.getRecordById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ── deleteRecord ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("deleteRecord: should set deleted=true (soft delete) and save")
    void deleteRecord_softDelete() {
        when(recordRepository.findByIdAndDeletedFalse(10L)).thenReturn(Optional.of(sampleRecord));
        when(recordRepository.save(any())).thenReturn(sampleRecord);

        recordService.deleteRecord(10L);

        assertThat(sampleRecord.isDeleted()).isTrue();
        verify(recordRepository).save(sampleRecord);
    }

    @Test
    @DisplayName("deleteRecord: should throw when record not found")
    void deleteRecord_notFound() {
        when(recordRepository.findByIdAndDeletedFalse(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recordService.deleteRecord(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ── updateRecord ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateRecord: should update all fields and save")
    void updateRecord_success() {
        FinancialRecordRequest request = buildRequest(new BigDecimal("999.00"),
                TransactionType.EXPENSE, "Rent", LocalDate.now().minusDays(1));
        request.setNotes("Updated note");

        when(recordRepository.findByIdAndDeletedFalse(10L)).thenReturn(Optional.of(sampleRecord));
        when(recordRepository.save(any())).thenReturn(sampleRecord);

        recordService.updateRecord(10L, request);

        verify(recordRepository).save(argThat(r ->
                r.getCategory().equals("Rent") &&
                r.getType() == TransactionType.EXPENSE &&
                r.getAmount().compareTo(new BigDecimal("999.00")) == 0));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private FinancialRecordRequest buildRequest(BigDecimal amount, TransactionType type,
                                                String category, LocalDate date) {
        FinancialRecordRequest req = new FinancialRecordRequest();
        req.setAmount(amount);
        req.setType(type);
        req.setCategory(category);
        req.setDate(date);
        return req;
    }
}
