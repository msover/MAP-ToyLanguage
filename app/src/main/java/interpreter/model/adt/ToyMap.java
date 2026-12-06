package interpreter.model.adt;

import interpreter.exceptions.AdtException;
import interpreter.model.adt.interfaces.IMap;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ToyMap<K, V> implements IMap<K, V> {

    private final Map<K, V> toyMap;

    public ToyMap() {
        this.toyMap = new LinkedHashMap<>();
    }

    @Override
    public synchronized void put(K key, V value) throws AdtException {
        if (this.containsKey(key)) throw new AdtException("Cannot have duplicate keys in maps");
        this.toyMap.put(key, value);
    }

    @Override
    public synchronized V lookup(K key) throws AdtException {
        if (!this.containsKey(key)) throw new AdtException("Cannot lookup on non-existent key");
        return this.toyMap.get(key);
    }

    @Override
    public synchronized boolean containsKey(K key) {
        return this.toyMap.containsKey(key);
    }

    @Override
    public synchronized void update(K key, V value) throws AdtException {
        if (!this.containsKey(key)) throw new AdtException("Cannot update on non-existent key");
        this.toyMap.replace(key, value);
    }

    @Override
    public synchronized void remove(K key) throws AdtException {
        if (!this.containsKey(key)) throw new AdtException("Cannot remove on non-existent key");
        this.toyMap.remove(key);
    }

    @Override
    public synchronized Map<K, V> toMap() {
        return Map.copyOf(this.toyMap);
    }

    @Override
    public synchronized IMap<K, V> copy() {
        ToyMap<K, V> copy = new ToyMap<>();
        copy.toyMap.putAll(this.toyMap);
        return copy;
    }

    @Override
    public synchronized int size() {
        return this.toyMap.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return this.toyMap.isEmpty();
    }

    @Override
    public synchronized String toString() {
        return this.toyMap.entrySet().stream()
                .map(entry -> entry.getKey() + " -> " + entry.getValue())
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
