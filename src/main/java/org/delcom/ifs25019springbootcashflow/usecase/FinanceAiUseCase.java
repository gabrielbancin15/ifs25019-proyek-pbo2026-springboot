package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25019springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25019springbootcashflow.domain.repository.ITransactionRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Use case pembuatan transaksi menggunakan AI.
 */
public class FinanceAiUseCase {

    private final IFinanceAiService aiService;
    private final ITransactionRepository transactionRepository;

    public FinanceAiUseCase(IFinanceAiService aiService, ITransactionRepository transactionRepository) {
        this.aiService = aiService;
        this.transactionRepository = transactionRepository;
    }

    /** Meminta AI menghasilkan daftar transaksi dari catatan keuangan bebas. */
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new ValidationException("Prompt catatan keuangan tidak boleh kosong");
        }
        return aiService.generateTransactions(prompt.trim());
    }

    /** Menyimpan transaksi hasil generasi AI untuk pengguna tertentu. */
    public List<Transaction> saveGeneratedTransactions(int userId, List<AiGeneratedTransaction> items)
            throws ValidationException {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Daftar transaksi hasil generate tidak boleh kosong");
        }
        List<Transaction> saved = new ArrayList<>();
        for (AiGeneratedTransaction item : items) {
            saved.add(transactionRepository.save(userId, item.description(), item.amount(), item.type()));
        }
        return saved;
    }
}
