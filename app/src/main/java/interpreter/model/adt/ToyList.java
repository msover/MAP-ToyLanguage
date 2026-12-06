package interpreter.model.adt;

import interpreter.exceptions.AdtException;
import interpreter.model.adt.interfaces.IList;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ToyList<E> implements IList<E> {

    private final ArrayList<E> toyList;

    public ToyList() {
        this.toyList = new ArrayList<>();
    }

    @Override
    public synchronized void append(E element) {
        this.toyList.add(element);
    }

    @Override
    public synchronized E get(int atPosition) throws AdtException {
        if (atPosition < 0 || atPosition >= toyList.size())
            throw new AdtException("Index " + atPosition + " out of bounds for list of size " + this.toyList.size());
        return this.toyList.get(atPosition);
    }

    @Override
    public synchronized List<E> toList() {
        return List.copyOf(this.toyList);
    }

    @Override
    public synchronized int size() {
        return this.toyList.size();
    }

    @Override
    public synchronized boolean isEmpty() {
        return this.toyList.isEmpty();
    }

    @Override
    public synchronized String toString() {
        return this.toyList.stream()
                .map(Object::toString)
                .collect(Collectors.joining(", ", "{", "}"));
    }
}
