package org.delcom.ifs25019springbootcashflow.adapter.repository;

import org.delcom.ifs25019springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25019springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25019springbootcashflow.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransactionRepositoryTest {

    @Test
    void saveAssignsIncrementingIdsAndFindsByUser() {
        TransactionRepository repository = new TransactionRepository();
        Transaction a = repository.save(1, "a", 10L, TransactionType.INCOME);
        Transaction b = repository.save(2, "b", 20L, TransactionType.EXPENSE);
        assertEquals(1, a.getId());
        assertEquals(2, b.getId());
        assertEquals(1, repository.findByUserId(1).size());
        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findById(2).isPresent());
        assertTrue(repository.findById(9).isEmpty());
        assertEquals(1, repository.findBy(t -> t.getAmount() > 15L).size());
    }

    @Test
    void updateAndDelete() {
        TransactionRepository repository = new TransactionRepository();
        Transaction a = repository.save(1, "a", 10L, TransactionType.INCOME);
        a.changeDescription("baru");
        repository.update(a);
        assertEquals("baru", repository.findById(a.getId()).orElseThrow().getDescription());
        assertThrows(EntityNotFoundException.class, () ->
                repository.update(new Transaction(999, 1, "x", 1L, TransactionType.INCOME)));

        assertTrue(repository.deleteById(a.getId()));
        assertFalse(repository.deleteById(a.getId()));
    }
}
