package org.delcom.ifs25019springbootcashflow.domain.entity;

import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    @Test
    void shortConstructorAndGetters() {
        Transaction t = new Transaction(1, 7, "Gaji", 5_000_000L, TransactionType.INCOME);
        assertEquals(1, t.getId());
        assertEquals(7, t.getUserId());
        assertEquals("Gaji", t.getDescription());
        assertEquals(5_000_000L, t.getAmount());
        assertEquals(TransactionType.INCOME, t.getType());
        assertNull(t.getProofPath());
        assertNotNull(t.getCreatedAt());
        assertTrue(t.isIncome());
    }

    @Test
    void signedAmountDependsOnType() {
        assertEquals(1000L, new Transaction(1, 1, "a", 1000L, TransactionType.INCOME).signedAmount());
        assertEquals(-1000L, new Transaction(2, 1, "b", 1000L, TransactionType.EXPENSE).signedAmount());
    }

    @Test
    void changeMethodsMutateState() {
        LocalDateTime now = LocalDateTime.now();
        Transaction t = new Transaction(1, 1, "a", 10L, TransactionType.EXPENSE, null, now);
        t.changeDescription("b");
        t.changeAmount(20L);
        t.changeType(TransactionType.INCOME);
        t.changeProofPath("proofs/x.png");
        assertEquals("b", t.getDescription());
        assertEquals(20L, t.getAmount());
        assertEquals(TransactionType.INCOME, t.getType());
        assertEquals("proofs/x.png", t.getProofPath());
        assertEquals(now, t.getCreatedAt());
    }

    @Test
    void typeLabelsAndParsing() {
        assertEquals("Pemasukan", TransactionType.INCOME.label());
        assertEquals("Pengeluaran", TransactionType.EXPENSE.label());
        assertEquals(TransactionType.INCOME, TransactionType.fromText(" income "));
        assertEquals(TransactionType.INCOME, TransactionType.fromText("Pemasukan"));
        assertEquals(TransactionType.INCOME, TransactionType.fromText("masuk"));
        assertEquals(TransactionType.EXPENSE, TransactionType.fromText("EXPENSE"));
        assertEquals(TransactionType.EXPENSE, TransactionType.fromText("pengeluaran"));
        assertEquals(TransactionType.EXPENSE, TransactionType.fromText("keluar"));
        assertNull(TransactionType.fromText("lain"));
        assertNull(TransactionType.fromText(null));
    }

    @Test
    void filterMatchesByType() {
        Transaction in = new Transaction(1, 1, "a", 1L, TransactionType.INCOME);
        Transaction out = new Transaction(2, 1, "b", 1L, TransactionType.EXPENSE);
        assertTrue(TransactionTypeFilter.ALL.matches(in));
        assertTrue(TransactionTypeFilter.ALL.matches(out));
        assertTrue(TransactionTypeFilter.INCOME.matches(in));
        assertFalse(TransactionTypeFilter.INCOME.matches(out));
        assertTrue(TransactionTypeFilter.EXPENSE.matches(out));
        assertFalse(TransactionTypeFilter.EXPENSE.matches(in));
        assertEquals("Semua tipe", TransactionTypeFilter.ALL.label());
        assertEquals("Pemasukan", TransactionTypeFilter.INCOME.label());
        assertEquals("Pengeluaran", TransactionTypeFilter.EXPENSE.label());
    }

    @Test
    void summaryComputesBalance() {
        FinanceSummary s = new FinanceSummary(3, 5_000L, 1_250L);
        assertEquals(3_750L, s.balance());
        assertEquals(3, s.count());
    }

    @Test
    void aiGeneratedTransactionValidatesAndTrims() {
        AiGeneratedTransaction ok = new AiGeneratedTransaction("  Kopi ", 15_000L, TransactionType.EXPENSE);
        assertEquals("Kopi", ok.description());
        assertThrows(ValidationException.class, () -> new AiGeneratedTransaction(null, 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> new AiGeneratedTransaction("  ", 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> new AiGeneratedTransaction("a", 0L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> new AiGeneratedTransaction("a", 1L, null));
    }
}
