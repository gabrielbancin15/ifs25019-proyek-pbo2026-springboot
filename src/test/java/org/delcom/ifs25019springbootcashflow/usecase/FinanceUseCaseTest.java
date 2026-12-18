package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FinanceUseCaseTest {

    private static final int USER = 1;
    private static final int OTHER = 2;

    private TransactionRepository repository;
    private FinanceUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new TransactionRepository();
        useCase = new FinanceUseCase(repository);
    }

    @Test
    void addAndListNewestFirst() throws Exception {
        useCase.addTransaction(USER, "  Gaji ", 5_000_000L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Makan", 25_000L, TransactionType.EXPENSE);
        List<Transaction> list = useCase.getTransactionsByUser(USER);
        assertEquals(2, list.size());
        assertEquals("Makan", list.get(0).getDescription());
        assertEquals("Gaji", list.get(1).getDescription());
    }

    @Test
    void addValidatesInput() {
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, " ", 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, null, 1L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "a", 0L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "a", -5L, TransactionType.INCOME));
        assertThrows(ValidationException.class, () -> useCase.addTransaction(USER, "a", 5L, null));
    }

    @Test
    void parseAmountHandlesValidAndInvalidText() throws Exception {
        assertEquals(1_000_000L, useCase.parseAmount("1000000"));
        assertEquals(1_500_000L, useCase.parseAmount(" 1.500.000 "));
        assertEquals(2_500L, useCase.parseAmount("2,500"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount(null));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("  "));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("abc"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("0"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("-100"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("1000.50"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("1,00"));
        assertThrows(ValidationException.class, () -> useCase.parseAmount("99999999999999999999999999"));
    }

    @Test
    void summaryAndBalance() throws Exception {
        useCase.addTransaction(USER, "Gaji", 5_000_000L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Kos", 1_200_000L, TransactionType.EXPENSE);
        useCase.addTransaction(USER, "Makan", 25_000L, TransactionType.EXPENSE);
        useCase.addTransaction(OTHER, "Bukan milik", 999L, TransactionType.INCOME);

        FinanceSummary summary = useCase.getSummary(USER);
        assertEquals(3, summary.count());
        assertEquals(5_000_000L, summary.totalIncome());
        assertEquals(1_225_000L, summary.totalExpense());
        assertEquals(3_775_000L, useCase.getBalance(USER));
        assertEquals(0L, useCase.getBalance(99));
    }

    @Test
    void filterSearchAndSort() throws Exception {
        useCase.addTransaction(USER, "Gaji bulanan", 5_000L, TransactionType.INCOME);
        useCase.addTransaction(USER, "Beli kopi", 15L, TransactionType.EXPENSE);
        useCase.addTransaction(USER, "Beli buku", 50L, TransactionType.EXPENSE);

        assertEquals(2, useCase.listTransactions(USER, "beli", null, null).size());
        assertEquals(1, useCase.listTransactions(USER, null, TransactionTypeFilter.INCOME, null).size());
        assertEquals(2, useCase.listTransactions(USER, "  ", TransactionTypeFilter.EXPENSE, SortOption.AMOUNT_DESC).size());
        assertEquals("Beli buku",
                useCase.listTransactions(USER, null, TransactionTypeFilter.EXPENSE, SortOption.AMOUNT_DESC).get(0).getDescription());
        assertEquals(2, useCase.searchTransactions(USER, "BELI").size());
        assertEquals("Gaji bulanan", useCase.sortTransactions(USER, SortOption.AMOUNT_DESC).get(0).getDescription());
        assertEquals(3, useCase.getAllTransactions().size());
    }

    @Test
    void updateForUserChangesFields() throws Exception {
        Transaction t = useCase.addTransaction(USER, "Lama", 10L, TransactionType.EXPENSE);
        useCase.updateTransactionForUser(USER, t.getId(), " Baru ", 99L, TransactionType.INCOME, "proofs/a.png", false);
        assertEquals("Baru", t.getDescription());
        assertEquals(99L, t.getAmount());
        assertEquals(TransactionType.INCOME, t.getType());
        assertEquals("proofs/a.png", t.getProofPath());

        useCase.updateTransactionForUser(USER, t.getId(), null, null, null, null, false);
        assertEquals("proofs/a.png", t.getProofPath());

        useCase.updateTransactionForUser(USER, t.getId(), null, null, null, null, true);
        assertNull(t.getProofPath());
    }

    @Test
    void updateRejectsInvalidOrForeignData() throws Exception {
        Transaction t = useCase.addTransaction(USER, "x", 10L, TransactionType.EXPENSE);
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(USER, t.getId(), " ", null, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(USER, t.getId(), null, 0L, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(OTHER, t.getId(), "y", null, null, null, false));
        assertThrows(ValidationException.class,
                () -> useCase.updateTransactionForUser(USER, 0, "y", null, null, null, false));
        assertThrows(EntityNotFoundException.class,
                () -> useCase.updateTransactionForUser(USER, 999, "y", null, null, null, false));
    }

    @Test
    void removeFlows() throws Exception {
        Transaction a = useCase.addTransaction(USER, "a", 1L, TransactionType.INCOME);
        Transaction b = useCase.addTransaction(USER, "b", 1L, TransactionType.INCOME);

        useCase.removeTransaction(a.getId());
        assertEquals(1, useCase.getTransactionsByUser(USER).size());
        assertThrows(EntityNotFoundException.class, () -> useCase.removeTransaction(a.getId()));
        assertThrows(ValidationException.class, () -> useCase.removeTransaction(-1));

        assertThrows(ValidationException.class, () -> useCase.removeTransactionForUser(OTHER, b.getId()));
        assertThrows(EntityNotFoundException.class, () -> useCase.removeTransactionForUser(USER, 999));
        useCase.removeTransactionForUser(USER, b.getId());
        assertTrue(useCase.getTransactionsByUser(USER).isEmpty());
    }
}
