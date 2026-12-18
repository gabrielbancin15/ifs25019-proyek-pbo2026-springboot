package org.delcom.ifs25019springbootcashflow.adapter.presenter;

import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Presenter yang memformat data dari use case menjadi teks siap tampil.
 * Format uang bukan tanggung jawab entity.
 */
public class FinancePresenter {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Contoh: {@code Rp 1,000,000.00}; nilai negatif menjadi {@code -Rp 1,000.00}. */
    public String formatMoney(long amount) {
        String body = String.format(Locale.US, "Rp %,.2f", new BigDecimal(amount).abs());
        return amount < 0 ? "-" + body : body;
    }

    /** Satu baris: {@code [id] keterangan | Rp 1,000,000.00 | [Pemasukan]}. */
    public String format(Transaction transaction) {
        return String.format(
                "[%d] %s | %s | [%s]",
                transaction.getId(),
                transaction.getDescription(),
                formatMoney(transaction.getAmount()),
                transaction.getType().label()
        );
    }

    public String formatCreatedAt(Transaction transaction) {
        return transaction.getCreatedAt().format(DATE_TIME_FORMAT);
    }

    public String formatType(Transaction transaction) {
        return transaction.getType().label();
    }

    public String formatBalance(long balance) {
        return "Saldo: " + formatMoney(balance);
    }

    public String formatSummary(FinanceSummary summary) {
        return String.format(
                "Transaksi: %d | Pemasukan: %s | Pengeluaran: %s | %s",
                summary.count(),
                formatMoney(summary.totalIncome()),
                formatMoney(summary.totalExpense()),
                formatBalance(summary.balance())
        );
    }

    public String formatList(List<Transaction> transactions, String header, String emptyMessage) {
        StringBuilder builder = new StringBuilder(header);
        if (transactions.isEmpty()) {
            return builder.append('\n').append(emptyMessage).toString();
        }
        String body = transactions.stream().map(this::format).collect(Collectors.joining("\n"));
        return builder.append('\n').append(body).toString();
    }

    public String showTransactions(List<Transaction> transactions) {
        return formatList(transactions, "Daftar Transaksi:", "- Data transaksi belum tersedia!");
    }

    public String showSearchResults(List<Transaction> transactions, String keyword) {
        return formatList(transactions, "Hasil Pencarian: \"" + keyword + "\"", "- Transaksi tidak ditemukan!");
    }

    public String showAddSuccess(Transaction transaction) {
        return "Berhasil menambah transaksi: " + format(transaction);
    }

    public String showRemoveSuccess() {
        return "Berhasil menghapus transaksi.";
    }

    public String showRemoveFailed(int id) {
        return String.format("[!] Gagal menghapus transaksi dengan ID: %d.", id);
    }

    public String showUpdateSuccess() {
        return "Berhasil mengubah transaksi.";
    }

    public String showUpdateFailed(int id) {
        return String.format("[!] Gagal mengubah transaksi dengan ID: %d.", id);
    }

    public String showInvalidId() {
        return "[!] ID tidak valid!";
    }

    public String showValidationError(String message) {
        return "[!] " + message;
    }
}
