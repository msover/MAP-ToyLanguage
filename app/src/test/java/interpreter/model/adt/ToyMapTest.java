package interpreter.model.adt;

import interpreter.exceptions.AdtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import interpreter.model.adt.interfaces.IMap;

import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ToyMapTest {

    private ToyMap<String, Integer> map;

    @BeforeEach
    void setUp() {
        map = new ToyMap<>();
    }

    @Test
    void newMapIsEmpty() {
        assertTrue(map.isEmpty());
        assertEquals(0, map.size());
    }

    @Test
    void lookupReturnsValueAfterPut() throws AdtException {
        map.put("v", 2);
        assertEquals(2, map.lookup("v"));
    }

    @Test
    void putIncreasesSize() throws AdtException {
        map.put("a", 1);
        map.put("b", 2);
        assertEquals(2, map.size());
        assertFalse(map.isEmpty());
    }

    @Test
    void putOnExistingKeyThrows() throws AdtException {
        map.put("v", 2);
        assertThrows(AdtException.class, () -> map.put("v", 3));
    }

    @Test
    void putOnExistingKeyKeepsOldValue() throws AdtException {
        map.put("v", 2);
        assertThrows(AdtException.class, () -> map.put("v", 3));
        assertEquals(2, map.lookup("v"));
    }

    @Test
    void lookupOfMissingKeyThrows() {
        assertThrows(AdtException.class, () -> map.lookup("missing"));
    }

    @Test
    void updateChangesValue() throws AdtException {
        map.put("v", 2);
        map.update("v", 5);
        assertEquals(5, map.lookup("v"));
        assertEquals(1, map.size());
    }

    @Test
    void updateOfMissingKeyThrows() {
        assertThrows(AdtException.class, () -> map.update("missing", 1));
    }

    @Test
    void updateOfMissingKeyDoesNotAddIt() {
        assertThrows(AdtException.class, () -> map.update("missing", 1));
        assertFalse(map.containsKey("missing"));
    }

    @Test
    void containsKeyReflectsPutKeys() throws AdtException {
        map.put("v", 2);
        assertTrue(map.containsKey("v"));
        assertFalse(map.containsKey("w"));
    }

    @Test
    void toStringShowsEntriesInInsertionOrder() throws AdtException {
        map.put("v", 2);
        map.put("a", 0);
        assertEquals("{v -> 2, a -> 0}", map.toString());
    }

    @Test
    void toStringOfEmptyMapIsEmptyBraces() {
        assertEquals("{}", map.toString());
    }

    @Test
    void removeDeletesTheKey() throws AdtException {
        map.put("a", 1);
        map.put("b", 2);
        map.remove("a");
        assertFalse(map.containsKey("a"));
        assertTrue(map.containsKey("b"));
        assertEquals(1, map.size());
    }

    @Test
    void removeOfMissingKeyThrows() {
        assertThrows(AdtException.class, () -> map.remove("missing"));
    }

    @Test
    void removedKeyCanBePutAgain() throws AdtException {
        map.put("a", 1);
        map.remove("a");
        map.put("a", 2);
        assertEquals(2, map.lookup("a"));
    }

    @Test
    void toMapContainsAllEntries() throws AdtException {
        map.put("a", 1);
        map.put("b", 2);
        assertEquals(java.util.Map.of("a", 1, "b", 2), map.toMap());
    }

    @Test
    void toMapOfEmptyMapIsEmpty() {
        assertTrue(map.toMap().isEmpty());
    }

    @Test
    void toMapIsReadOnly() throws AdtException {
        map.put("a", 1);
        assertThrows(UnsupportedOperationException.class, () -> map.toMap().put("b", 2));
        assertThrows(UnsupportedOperationException.class, () -> map.toMap().remove("a"));
    }

    @Test
    void toMapIsACopy() throws AdtException {
        map.put("a", 1);
        var copy = map.toMap();
        map.put("b", 2);
        map.update("a", 5);
        assertEquals(java.util.Map.of("a", 1), copy);
    }

    @Test
    void concurrentPutsWithDistinctKeysLoseNoEntry() {
        try (var executor = Executors.newFixedThreadPool(8)) {
            IntStream.range(0, 10_000).forEach(i -> executor.submit(() -> {
                map.put("k" + i, i);
                return null;
            }));
        } // waits for all the tasks
        assertEquals(10_000, map.size());
        IntStream.range(0, 10_000).forEach(i -> assertTrue(map.containsKey("k" + i)));
    }

    @Test
    void copyHasTheSameEntriesInTheSameOrder() throws AdtException {
        map.put("b", 2);
        map.put("a", 1);
        map.put("c", 3);
        IMap<String, Integer> copy = map.copy();
        assertEquals(map.toMap(), copy.toMap());
        assertEquals(map.toString(), copy.toString());
    }

    @Test
    void copyIsANewObject() {
        assertNotSame(map, map.copy());
    }

    @Test
    void changingTheCopyDoesNotChangeTheOriginal() throws AdtException {
        map.put("a", 1);
        map.put("b", 2);
        IMap<String, Integer> copy = map.copy();
        copy.update("a", 10);
        copy.put("c", 3);
        copy.remove("b");
        assertEquals("{a -> 1, b -> 2}", map.toString());
    }

    @Test
    void changingTheOriginalDoesNotChangeTheCopy() throws AdtException {
        map.put("a", 1);
        map.put("b", 2);
        IMap<String, Integer> copy = map.copy();
        map.update("a", 10);
        map.put("c", 3);
        map.remove("b");
        assertEquals("{a -> 1, b -> 2}", copy.toString());
    }

    @Test
    void copyOfAnEmptyMapIsEmptyAndStillAcceptsPuts() throws AdtException {
        IMap<String, Integer> copy = map.copy();
        assertTrue(copy.isEmpty());
        copy.put("a", 1);
        assertEquals(1, copy.size());
        assertTrue(map.isEmpty());
    }

    @Test
    void copyIsShallowAndSharesTheValueObjects() throws AdtException {
        ToyMap<String, Object> objects = new ToyMap<>();
        Object value = new Object();
        objects.put("v", value);
        assertSame(value, objects.copy().lookup("v"));
    }
}
