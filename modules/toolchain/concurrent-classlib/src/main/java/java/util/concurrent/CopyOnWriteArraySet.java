package java.util.concurrent;

import java.io.Serializable;
import java.util.AbstractSet;
import java.util.Collection;
import java.util.Iterator;

public class CopyOnWriteArraySet<E> extends AbstractSet<E> implements Serializable {

    private final CopyOnWriteArrayList<E> list;

    public CopyOnWriteArraySet() {
        list = new CopyOnWriteArrayList<>();
    }

    public CopyOnWriteArraySet(Collection<? extends E> items) {
        list = new CopyOnWriteArrayList<>();
        list.addAllAbsent(items);
    }

    @Override
    public int size() {
        return list.size();
    }

    @Override
    public boolean contains(Object item) {
        return list.contains(item);
    }

    @Override
    public boolean add(E item) {
        return list.addIfAbsent(item);
    }

    @Override
    public boolean addAll(Collection<? extends E> items) {
        return list.addAllAbsent(items) > 0;
    }

    @Override
    public boolean remove(Object item) {
        return list.remove(item);
    }

    @Override
    public boolean removeAll(Collection<?> items) {
        return list.removeAll(items);
    }

    @Override
    public void clear() {
        list.clear();
    }

    @Override
    public Iterator<E> iterator() {
        return list.iterator();
    }
}
