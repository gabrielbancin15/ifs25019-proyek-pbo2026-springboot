package org.delcom.ifs25019springbootcashflow.adapter.presenter;

import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinancePresenterTest {

    private final FinancePresenter presenter = new FinancePresenter();
    private final Transaction income = new Transaction(
            1, 1, "Gaji", 1_000_000L, TransactionType.INCOME, null, LocalDateTime.of(2026, 3, 5, 9, 7));

    @Test
    void formatsMoneyWithThousandsSeparatorAndTwoDecimals() {
        assertEquals("Rp 1,000,000.00", presenter.formatMoney(1_000_000L));
        assertEquals("Rp 0.00", presenter.formatMoney(0L));
        assertEquals("-Rp 25,000.00", presenter.formatMoney(-25_000L));
        assertEquals("Saldo: Rp 4,975,000.00", presenter.formatBalance(4_975_000L));
    }

    @Test
    void formatsSingleTransaction() {
        assertEquals("[1] Gaji | Rp 1,000,000.00 | [Pemasukan]", presenter.format(income));
        assertEquals("05/03/2026 09:07", presenter.formatCreatedAt(income));
        assertEquals("Pemasukan", presenter.formatType(income));
    }

    @Test
    void formatsSummary() {
        String text = presenter.formatSummary(new FinanceSummary(2, 5_000_000L, 25_000L));
        assertTrue(text.contains("Transaksi: 2"));
        assertTrue(text.contains("Pemasukan: Rp 5,000,000.00"));
        assertTrue(text.contains("Pengeluaran: Rp 25,000.00"));
        assertTrue(text.contains("Saldo: Rp 4,975,000.00"));
    }

    @Test
    void formatsListsAndMessages() {
        assertTrue(presenter.showTransactions(List.of(income)).contains("[1] Gaji"));
        assertTrue(presenter.showTransactions(List.of()).contains("belum tersedia"));
        assertTrue(presenter.showSearchResults(List.of(), "x").contains("tidak ditemukan"));
        assertTrue(presenter.showSearchResults(List.of(income), "gaji").contains("Hasil Pencarian"));
        assertTrue(presenter.showAddSuccess(income).startsWith("Berhasil menambah transaksi"));
        assertEquals("Berhasil menghapus transaksi.", presenter.showRemoveSuccess());
        assertTrue(presenter.showRemoveFailed(3).contains("3"));
        assertEquals("Berhasil mengubah transaksi.", presenter.showUpdateSuccess());
        assertTrue(presenter.showUpdateFailed(4).contains("4"));
        assertEquals("[!] ID tidak valid!", presenter.showInvalidId());
        assertEquals("[!] oops", presenter.showValidationError("oops"));
    }
}
