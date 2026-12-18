package org.delcom.ifs25019springbootcashflow.usecase;

import org.delcom.ifs25019springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25019springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25019springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FinanceAiUseCaseTest {

    private InMemoryFinanceAiService aiService;
    private TransactionRepository repository;
    private FinanceAiUseCase useCase;

    @BeforeEach
    void setUp() {
        aiService = new InMemoryFinanceAiService();
        repository = new TransactionRepository();
        useCase = new FinanceAiUseCase(aiService, repository);
    }

    @Test
    void generateRejectsBlankPrompt() {
        assertThrows(ValidationException.class, () -> useCase.generateTransactions(null));
        assertThrows(ValidationException.class, () -> useCase.generateTransactions("   "));
    }

    @Test
    void generateReturnsServiceResult() throws Exception {
        List<AiGeneratedTransaction> result = useCase.generateTransactions("  gaji dan makan ");
        assertEquals(2, result.size());
        assertTrue(result.get(0).description().contains("gaji dan makan"));
    }

    @Test
    void generatePropagatesAiFailure() {
        aiService.setSimulateFailure(true);
        assertThrows(DomainException.class, () -> useCase.generateTransactions("x"));
    }

    @Test
    void saveGeneratedPersistsAll() throws Exception {
        List<AiGeneratedTransaction> items = List.of(
                new AiGeneratedTransaction("Gaji", 5_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan", 20L, TransactionType.EXPENSE)
        );
        List<Transaction> saved = useCase.saveGeneratedTransactions(1, items);
        assertEquals(2, saved.size());
        assertEquals(2, repository.findByUserId(1).size());
    }

    @Test
    void saveGeneratedRejectsEmpty() {
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(1, null));
        assertThrows(ValidationException.class, () -> useCase.saveGeneratedTransactions(1, List.of()));
    }
}
