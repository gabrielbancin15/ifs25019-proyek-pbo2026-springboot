package org.delcom.ifs25019springbootcashflow.domain.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SortOptionTest {

    private final LocalDateTime base = LocalDateTime.of(2026, 1, 1, 10, 0);

    private List<Transaction> sample() {
        return new ArrayList<>(List.of(
                new Transaction(1, 1, "beta", 300L, TransactionType.INCOME, null, base),
                new Transaction(2, 1, "Alpha", 100L, TransactionType.EXPENSE, null, base.plusHours(1)),
                new Transaction(3, 1, "gamma", 200L, TransactionType.INCOME, null, base.plusHours(2))
        ));
    }

    private List<Integer> ids(SortOption option) {
        List<Transaction> list = sample();
        list.sort(option.comparator());
        return list.stream().map(Transaction::getId).toList();
    }

    @Test
    void sortsByEachOption() {
        assertEquals(List.of(3, 2, 1), ids(SortOption.NEWEST_FIRST));
        assertEquals(List.of(1, 2, 3), ids(SortOption.OLDEST_FIRST));
        assertEquals(List.of(1, 3, 2), ids(SortOption.AMOUNT_DESC));
        assertEquals(List.of(2, 3, 1), ids(SortOption.AMOUNT_ASC));
        assertEquals(List.of(2, 1, 3), ids(SortOption.DESCRIPTION_ASC));
        assertEquals(List.of(3, 1, 2), ids(SortOption.DESCRIPTION_DESC));
        assertEquals(List.of(3, 1, 2), ids(SortOption.INCOME_FIRST));
        assertEquals(List.of(2, 3, 1), ids(SortOption.EXPENSE_FIRST));
    }

    @Test
    void nullCreatedAtGoesLast() {
        List<Transaction> list = new ArrayList<>(List.of(
                new Transaction(1, 1, "a", 1L, TransactionType.INCOME, null, null),
                new Transaction(2, 1, "b", 1L, TransactionType.INCOME, null, base)
        ));
        list.sort(SortOption.OLDEST_FIRST.comparator());
        assertEquals(2, list.get(0).getId());

        list.sort(SortOption.NEWEST_FIRST.comparator());
        assertEquals(2, list.get(0).getId());
    }

    @Test
    void everyOptionHasLabel() {
        for (SortOption option : SortOption.values()) {
            assertFalse(option.label().isBlank());
        }
        assertEquals("Terbaru", SortOption.NEWEST_FIRST.label());
    }
}
