package org.delcom.ifs25019springbootcashflow.adapter.ai;

import org.delcom.ifs25019springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25019springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryFinanceAiServiceTest {

    @Test
    void returnsDefaultWhenNoCannedResponses() throws Exception {
        List<AiGeneratedTransaction> result = new InMemoryFinanceAiService().generateTransactions(" gaji ");
        assertEquals(2, result.size());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
    }

    @Test
    void returnsCannedResponses() throws Exception {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService(
                List.of(new AiGeneratedTransaction("A", 1L, TransactionType.INCOME)));
        service.addCannedResponse("B", 2L, TransactionType.EXPENSE);
        assertEquals(2, service.generateTransactions("x").size());
    }

    @Test
    void nullDefaultResponsesAreIgnored() throws Exception {
        assertEquals(2, new InMemoryFinanceAiService(null).generateTransactions("x").size());
    }

    @Test
    void validatesPromptAndSimulatesFailure() {
        InMemoryFinanceAiService service = new InMemoryFinanceAiService();
        assertThrows(ValidationException.class, () -> service.generateTransactions(null));
        assertThrows(ValidationException.class, () -> service.generateTransactions("  "));
        service.setSimulateFailure(true);
        assertThrows(DomainException.class, () -> service.generateTransactions("x"));
    }
}
