package org.delcom.ifs25019springbootcashflow.domain.entity;

/**
 * Ringkasan keuangan: jumlah transaksi, total pemasukan, total pengeluaran, dan saldo.
 */
public record FinanceSummary(int count, long totalIncome, long totalExpense) {

    public long balance() {
        return totalIncome - totalExpense;
    }
}
