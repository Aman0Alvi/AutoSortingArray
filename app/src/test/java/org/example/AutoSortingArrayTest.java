package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AutoSortingArrayTest {

    @Test
    void addKeepsThingsSortedAndUnique() {
        AutoSortingArray arr = new AutoSortingArray();

        assertTrue(arr.add(5));
        assertTrue(arr.add(1));
        assertTrue(arr.add(10));
        assertFalse(arr.add(5)); // duplicate

        assertEquals(3, arr.size());
        assertEquals(1, arr.get(0));
        assertEquals(5, arr.get(1));
        assertEquals(10, arr.get(2));
    }

    @Test
    void indexOfMatchesGet() {
        AutoSortingArray arr = new AutoSortingArray();
        arr.add(100);
        arr.add(3);
        arr.add(50);

        assertEquals(0, arr.indexOf(3));
        assertEquals(1, arr.indexOf(50));
        assertEquals(2, arr.indexOf(100));
        assertEquals(-1, arr.indexOf(9999));
    }

    @Test
    void removeAtWorks() {
        AutoSortingArray arr = new AutoSortingArray();
        arr.add(2);
        arr.add(4);
        arr.add(6);

        int removed = arr.removeAt(1);
        assertEquals(4, removed);
        assertEquals(2, arr.size());
        assertEquals(2, arr.get(0));
        assertEquals(6, arr.get(1));
    }

    @Test
    void removeValueWorks() {
        AutoSortingArray arr = new AutoSortingArray();
        arr.add(7);
        arr.add(9);

        assertTrue(arr.removeValue(7));
        assertFalse(arr.removeValue(7));
        assertEquals(1, arr.size());
        assertEquals(9, arr.get(0));
    }
}
