package org.delcom.ifs25019springbootcashflow.domain.entity;

import java.util.Locale;

/**
 * Jenis transaksi keuangan: pemasukan atau pengeluaran.
 */
public enum TransactionType {
    INCOME,
    EXPENSE;

    public String label() {
        return switch (this) {
            case INCOME -> "Pemasukan";
            case EXPENSE -> "Pengeluaran";
        };
    }

    /** Memetakan teks bebas (mis. dari AI) ke tipe; null jika tidak dikenali. */
    public static TransactionType fromText(String text) {
        if (text == null) {
            return null;
        }
        String normalized = text.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "INCOME", "PEMASUKAN", "MASUK" -> INCOME;
            case "EXPENSE", "PENGELUARAN", "KELUAR" -> EXPENSE;
            default -> null;
        };
    }
}
