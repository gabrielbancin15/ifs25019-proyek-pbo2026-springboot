package org.delcom.ifs25019springbootcashflow.domain.entity;

import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;

/**
 * Representasi transaksi hasil generasi AI sebelum disimpan ke basis data.
 */
public record AiGeneratedTransaction(String description, long amount, TransactionType type) {

    public AiGeneratedTransaction {
        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Keterangan transaksi tidak boleh kosong");
        }
        if (amount <= 0) {
            throw new ValidationException("Jumlah transaksi harus lebih dari nol");
        }
        if (type == null) {
            throw new ValidationException("Tipe transaksi tidak boleh kosong");
        }
        description = description.trim();
    }
}
