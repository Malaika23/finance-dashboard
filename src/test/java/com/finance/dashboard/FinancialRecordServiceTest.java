package com.finance.dashboard;

import com.finance.dashboard.dto.request.CreateRecordRequest;
import com.finance.dashboard.dto.request.UpdateStatusRequest;
import com.finance.dashboard.dto.response.FinancialRecordResponse;
import com.finance.dashboard.entity.*;
import com.finance.dashboard.exception.InvalidOperationException;
import com.finance.dashboard.exception.ResourceNotFoundException;
import com.finance.dashboard.repository.FinancialRecordRepository;
import com.finance.dashboard.repository.UserRepository;
import com.finance.dashboard.service.AuditService;
import com.finance.dashboard.service.impl.FinancialRecordServiceImpl;
import com.finance.dashboard.util.ReferenceNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FinancialRecordService Unit Tests")
class FinancialRecordServiceTest {

    @Mock private FinancialRecordRepository recordRepository;
    @Mock private UserRepository userRepository;
    @Mock private ReferenceNumberGenerator refGen;
    @Mock private AuditService auditService;

    @InjectMocks
    private FinancialRecordServiceImpl recordService;

    private User accountant;
    private FinancialRecord pendingRecord;
    private FinancialRecord approvedRecord;

    @BeforeEach
    void setUp() {
        accountant = User.builder()
                .id(1L).role(Role.ACCOUNTANT).active(true).build();

        pendingRecord = FinancialRecord.builder()
                .id(10L)
                .referenceNumber("TXN-2024-00000001")
                .amount(new BigDecimal("5000.00"))
                .type(TransactionType.EXPENSE)
                .category("Office")
                .transactionDate(LocalDate.now())
                .status(TransactionStatus.PENDING)
                .createdBy(1L)
                .deleted(false)
                .build();

        approvedRecord = FinancialRecord.builder()
                .id(11L)
                .referenceNumber("TXN-2024-00000002")
                .amount(new BigDecimal("10000.00"))
                .type(TransactionType.INCOME)
                .category("Revenue")
                .transactionDate(LocalDate.now().minusDays(5))
                .status(TransactionStatus.APPROVED)
                .createdBy(1L)
                .deleted(false)
                .build();
    }

    @Nested
    @DisplayName("createRecord")
    class CreateRecordTests {

        @Test
        @DisplayName("Creates record with PENDING status and generated reference number")
        void createRecord_ValidRequest_ReturnsPendingRecord() {
            // Arrange
            CreateRecordRequest request = new CreateRecordRequest();
            request.setAmount(new BigDecimal("3000.00"));
            request.setType(TransactionType.INCOME);
            request.setCategory("Consulting");
            request.setTransactionDate(LocalDate.now());
            request.setNotes("Test consulting income");

            when(refGen.generate()).thenReturn("TXN-2024-99999999");
            when(userRepository.findById(1L)).thenReturn(Optional.of(accountant));
            when(recordRepository.save(any(FinancialRecord.class))).thenAnswer(inv -> {
                FinancialRecord r = inv.getArgument(0);
                r = FinancialRecord.builder()
                        .id(100L)
                        .referenceNumber(r.getReferenceNumber())
                        .amount(r.getAmount())
                        .type(r.getType())
                        .category(r.getCategory())
                        .transactionDate(r.getTransactionDate())
                        .status(TransactionStatus.PENDING)
                        .createdBy(1L)
                        .deleted(false)
                        .build();
                return r;
            });

            // Act
            FinancialRecordResponse result = recordService.createRecord(request, 1L);

            // Assert
            assertThat(result.getStatus()).isEqualTo(TransactionStatus.PENDING);
            assertThat(result.getReferenceNumber()).isEqualTo("TXN-2024-99999999");
            assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("3000.00"));
        }
    }

    @Nested
    @DisplayName("updateRecord")
    class UpdateRecordTests {

        @Test
        @DisplayName("Throws InvalidOperationException when editing an APPROVED record")
        void updateRecord_ApprovedStatus_ThrowsInvalidOperationException() {
            // Arrange
            when(recordRepository.findByIdAndDeletedFalse(11L))
                    .thenReturn(Optional.of(approvedRecord));

            // Act & Assert
            assertThatThrownBy(() -> recordService.updateRecord(
                    11L,
                    new com.finance.dashboard.dto.request.UpdateRecordRequest(),
                    1L))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("PENDING records can be edited");
        }

        @Test
        @DisplayName("Throws ResourceNotFoundException for non-existent or deleted record")
        void updateRecord_NonExistentId_ThrowsResourceNotFoundException() {
            when(recordRepository.findByIdAndDeletedFalse(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> recordService.updateRecord(
                    999L,
                    new com.finance.dashboard.dto.request.UpdateRecordRequest(),
                    1L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("softDeleteRecord")
    class SoftDeleteTests {

        @Test
        @DisplayName("Throws InvalidOperationException when deleting an APPROVED record")
        void softDeleteRecord_ApprovedRecord_ThrowsInvalidOperationException() {
            when(recordRepository.findByIdAndDeletedFalse(11L))
                    .thenReturn(Optional.of(approvedRecord));

            assertThatThrownBy(() -> recordService.softDeleteRecord(11L, 1L))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("void the record first");
        }

        @Test
        @DisplayName("Soft-deletes a PENDING record successfully")
        void softDeleteRecord_PendingRecord_SetsDeletedTrue() {
            when(recordRepository.findByIdAndDeletedFalse(10L))
                    .thenReturn(Optional.of(pendingRecord));
            when(userRepository.findById(1L)).thenReturn(Optional.of(accountant));
            when(recordRepository.save(any())).thenReturn(pendingRecord);

            assertThatCode(() -> recordService.softDeleteRecord(10L, 1L))
                    .doesNotThrowAnyException();

            assertThat(pendingRecord.isDeleted()).isTrue();
        }
    }

    @Nested
    @DisplayName("updateStatus")
    class UpdateStatusTests {

        @Test
        @DisplayName("Approves a PENDING record successfully")
        void updateStatus_ApprovePending_SetsStatusApproved() {
            // Arrange
            User manager = User.builder().id(2L).role(Role.FINANCE_MANAGER).active(true).build();
            UpdateStatusRequest req = new UpdateStatusRequest();
            req.setStatus(TransactionStatus.APPROVED);
            req.setRemarks("Looks good");

            when(recordRepository.findByIdAndDeletedFalse(10L))
                    .thenReturn(Optional.of(pendingRecord));
            when(userRepository.findById(2L)).thenReturn(Optional.of(manager));
            when(recordRepository.save(any())).thenReturn(pendingRecord);

            // Act
            recordService.updateStatus(10L, req, 2L);

            // Assert
            assertThat(pendingRecord.getStatus()).isEqualTo(TransactionStatus.APPROVED);
            assertThat(pendingRecord.getApprovedBy()).isEqualTo(2L);
        }

        @Test
        @DisplayName("Throws InvalidOperationException when voiding a PENDING record")
        void updateStatus_VoidPending_ThrowsInvalidOperationException() {
            UpdateStatusRequest req = new UpdateStatusRequest();
            req.setStatus(TransactionStatus.VOIDED);

            when(recordRepository.findByIdAndDeletedFalse(10L))
                    .thenReturn(Optional.of(pendingRecord));

            assertThatThrownBy(() -> recordService.updateStatus(10L, req, 1L))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("Only APPROVED records can be voided");
        }

        @Test
        @DisplayName("Throws InvalidOperationException when approving an already APPROVED record")
        void updateStatus_ApproveAlreadyApproved_ThrowsInvalidOperationException() {
            UpdateStatusRequest req = new UpdateStatusRequest();
            req.setStatus(TransactionStatus.APPROVED);

            when(recordRepository.findByIdAndDeletedFalse(11L))
                    .thenReturn(Optional.of(approvedRecord));

            assertThatThrownBy(() -> recordService.updateStatus(11L, req, 1L))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("already in status");
        }
    }
}
