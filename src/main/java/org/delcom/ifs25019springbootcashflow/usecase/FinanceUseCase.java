package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.domain.entity.FinanceSummary;
import org.delcom.ifs25019springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25019springbootcashflow.domain.repository.ITransactionRepository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Use case logika bisnis cashflow. Tidak melakukan I/O UI — hanya memproses data
 * dan melempar checked exception domain jika operasi tidak valid.
 */
public class FinanceUseCase {
    private final ITransactionRepository transactionRepository;

    public FinanceUseCase(ITransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /** Semua transaksi milik satu pengguna, terbaru di atas. */
    public List<Transaction> getTransactionsByUser(int userId) {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    /**
     * Transaksi pengguna dengan pencarian keterangan, filter tipe, dan urutan.
     * Keyword kosong/null diabaikan. Filter/sort null memakai default (semua + terbaru).
     */
    public List<Transaction> listTransactions(
            int userId,
            String keyword,
            TransactionTypeFilter typeFilter,
            SortOption sortOption
    ) {
        TransactionTypeFilter filter = typeFilter == null ? TransactionTypeFilter.ALL : typeFilter;
        SortOption sort = sortOption == null ? SortOption.NEWEST_FIRST : sortOption;

        Stream<Transaction> stream = transactionRepository.findByUserId(userId).stream()
                .filter(filter::matches);

        if (keyword != null && !keyword.isBlank()) {
            String lower = keyword.trim().toLowerCase(Locale.ROOT);
            stream = stream.filter(t -> t.getDescription().toLowerCase(Locale.ROOT).contains(lower));
        }
        return stream.sorted(sort.comparator()).toList();
    }

    /** Semua transaksi (admin). */
    public List<Transaction> getAllTransactions() {
        return transactionRepository.findAll();
    }

    /** Menghitung ringkasan (total, pemasukan, pengeluaran, saldo) milik satu pengguna. */
    public FinanceSummary getSummary(int userId) {
        List<Transaction> all = transactionRepository.findByUserId(userId);
        long income = all.stream().filter(Transaction::isIncome).mapToLong(Transaction::getAmount).sum();
        long expense = all.stream().filter(t -> !t.isIncome()).mapToLong(Transaction::getAmount).sum();
        return new FinanceSummary(all.size(), income, expense);
    }

    /** Saldo = total pemasukan - total pengeluaran. */
    public long getBalance(int userId) {
        return getSummary(userId).balance();
    }

    /** Mengubah teks jumlah menjadi long positif; menolak kosong, non-numerik, dan <= 0. */
    public long parseAmount(String amountText) throws ValidationException {
        if (amountText == null || amountText.isBlank()) {
            throw new ValidationException("Jumlah tidak boleh kosong");
        }
        String cleaned = amountText.trim();
        // Hanya menerima bilangan bulat, dengan pemisah ribuan yang valid
        // (mis. 1.500.000 atau 2,500). Desimal seperti 1000.50 ditolak.
        if (!cleaned.matches("^\\d{1,3}([.,]\\d{3})*$") && !cleaned.matches("^\\d+$")) {
            throw new ValidationException("Jumlah harus berupa angka bulat");
        }
        cleaned = cleaned.replace(".", "").replace(",", "");
        long amount;
        try {
            amount = Long.parseLong(cleaned);
        } catch (NumberFormatException ex) {
            throw new ValidationException("Jumlah harus berupa angka");
        }
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih dari nol");
        }
        return amount;
    }

    /** Menambah transaksi baru setelah validasi. */
    public Transaction addTransaction(int userId, String description, long amount, TransactionType type)
            throws ValidationException {
        validateDescription(description);
        validateAmount(amount);
        if (type == null) {
            throw new ValidationException("Tipe transaksi tidak boleh kosong");
        }
        return transactionRepository.save(userId, description.trim(), amount, type);
    }

    /** Menghapus transaksi berdasarkan ID; melempar exception jika tidak ditemukan. */
    public void removeTransaction(int id) throws EntityNotFoundException, ValidationException {
        validateId(id);
        if (!transactionRepository.deleteById(id)) {
            throw new EntityNotFoundException(id);
        }
    }

    /** Menghapus transaksi milik pengguna tertentu. */
    public void removeTransactionForUser(int userId, int id) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwned(userId, id);
        removeTransaction(transaction.getId());
    }

    /**
     * Mengubah keterangan, jumlah, tipe, dan/atau bukti. Parameter {@code null} berarti tidak diubah
     * (kecuali {@code clearProof=true} untuk menghapus bukti).
     */
    public void updateTransactionForUser(
            int userId,
            int id,
            String description,
            Long amount,
            TransactionType type,
            String proofPath,
            boolean clearProof
    ) throws EntityNotFoundException, ValidationException {
        Transaction transaction = requireOwned(userId, id);
        if (description != null) {
            validateDescription(description);
            transaction.changeDescription(description.trim());
        }
        if (amount != null) {
            validateAmount(amount);
            transaction.changeAmount(amount);
        }
        if (type != null) {
            transaction.changeType(type);
        }
        if (clearProof) {
            transaction.changeProofPath(null);
        } else if (proofPath != null) {
            transaction.changeProofPath(proofPath);
        }
        transactionRepository.update(transaction);
    }

    /** Pencarian keterangan (case-insensitive), terbaru di atas. */
    public List<Transaction> searchTransactions(int userId, String keyword) {
        return listTransactions(userId, keyword, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    /** Mengurutkan transaksi pengguna sesuai {@link SortOption}. */
    public List<Transaction> sortTransactions(int userId, SortOption option) {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, option);
    }

    private Transaction requireOwned(int userId, int id) throws EntityNotFoundException, ValidationException {
        validateId(id);
        Optional<Transaction> found = transactionRepository.findById(id);
        if (found.isEmpty()) {
            throw new EntityNotFoundException(id);
        }
        Transaction transaction = found.get();
        if (transaction.getUserId() != userId) {
            throw new ValidationException("Transaksi tidak milik pengguna ini");
        }
        return transaction;
    }

    private static void validateId(int id) throws ValidationException {
        if (id <= 0) {
            throw new ValidationException("ID tidak valid");
        }
    }

    private static void validateDescription(String description) throws ValidationException {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Keterangan tidak boleh kosong");
        }
    }

    private static void validateAmount(long amount) throws ValidationException {
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih dari nol");
        }
    }
}
