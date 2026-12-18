package org.delcom.ifs25019springbootcashflow.domain.entity;

import java.util.Comparator;

/**
 * Kriteria pengurutan transaksi. Setiap opsi membawa comparator-nya sendiri
 * sehingga logika pengurutan terpusat di domain.
 */
public enum SortOption {
    /** Transaksi terbaru (createdAt / id terbesar) di atas. */
    NEWEST_FIRST(Comparator
            .comparing(Transaction::getCreatedAt, Comparator.nullsLast(Comparator.<java.time.LocalDateTime>reverseOrder()))
            .thenComparing(Transaction::getId, Comparator.reverseOrder())),

    /** Transaksi terlama di atas. */
    OLDEST_FIRST(Comparator
            .comparing(Transaction::getCreatedAt, Comparator.nullsLast(Comparator.<java.time.LocalDateTime>naturalOrder()))
            .thenComparing(Transaction::getId)),

    /** Jumlah terbesar di atas. */
    AMOUNT_DESC(Comparator.comparingLong(Transaction::getAmount).reversed()
            .thenComparing(Transaction::getId, Comparator.reverseOrder())),

    /** Jumlah terkecil di atas. */
    AMOUNT_ASC(Comparator.comparingLong(Transaction::getAmount)
            .thenComparing(Transaction::getId, Comparator.reverseOrder())),

    /** Keterangan A-Z (case-insensitive). */
    DESCRIPTION_ASC(Comparator.comparing(Transaction::getDescription, String.CASE_INSENSITIVE_ORDER)),

    /** Keterangan Z-A (case-insensitive). */
    DESCRIPTION_DESC(Comparator.comparing(Transaction::getDescription, String.CASE_INSENSITIVE_ORDER).reversed()),

    /** Pemasukan dahulu, lalu yang terbaru. */
    INCOME_FIRST(Comparator.comparing((Transaction t) -> t.getType() != TransactionType.INCOME)
            .thenComparing(Transaction::getId, Comparator.reverseOrder())),

    /** Pengeluaran dahulu, lalu yang terbaru. */
    EXPENSE_FIRST(Comparator.comparing((Transaction t) -> t.getType() != TransactionType.EXPENSE)
            .thenComparing(Transaction::getId, Comparator.reverseOrder()));

    private final Comparator<Transaction> comparator;

    SortOption(Comparator<Transaction> comparator) {
        this.comparator = comparator;
    }

    public Comparator<Transaction> comparator() {
        return comparator;
    }

    public String label() {
        return switch (this) {
            case NEWEST_FIRST -> "Terbaru";
            case OLDEST_FIRST -> "Terlama";
            case AMOUNT_DESC -> "Jumlah terbesar";
            case AMOUNT_ASC -> "Jumlah terkecil";
            case DESCRIPTION_ASC -> "Keterangan A-Z";
            case DESCRIPTION_DESC -> "Keterangan Z-A";
            case INCOME_FIRST -> "Pemasukan dulu";
            case EXPENSE_FIRST -> "Pengeluaran dulu";
        };
    }
}
