package ua.lab2.list;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.RandomAccess;

public class MyArrayList extends AbstractMyList implements RandomAccess {

    private static final int DEFAULT_CAPACITY = 10;
    private static final int MAX_CAPACITY = Integer.MAX_VALUE - 8;

    private Object[] data;
    private int modCount;

    public MyArrayList() {
        this(DEFAULT_CAPACITY);
    }

    public MyArrayList(int initialCapacity) {
        if (initialCapacity < 0) {
            throw new IllegalArgumentException("Illegal capacity: " + initialCapacity);
        }
        data = new Object[initialCapacity];
    }

    @SuppressWarnings("this-escape")
    public MyArrayList(Object[] c) {
        this(Math.max(c.length, DEFAULT_CAPACITY));
        addAll(c);
    }

    private void ensureCapacity(int minCapacity) {
        if (minCapacity < 0 || minCapacity > MAX_CAPACITY) {
            throw new OutOfMemoryError("Required capacity is too large");
        }
        if (minCapacity <= data.length) {
            return;
        }
        long grown = (long) data.length + (data.length >> 1) + 1;
        int newCapacity = (int) Math.min(Math.max(grown, minCapacity), MAX_CAPACITY);
        Object[] newData = new Object[newCapacity];
        System.arraycopy(data, 0, newData, 0, size);
        data = newData;
    }

    public int capacity() {
        return data.length;
    }

    public void trimToSize() {
        if (data.length > size) {
            Object[] newData = new Object[size];
            System.arraycopy(data, 0, newData, 0, size);
            data = newData;
        }
    }

    @Override
    public void add(int index, Object element) {
        checkPositionIndex(index);
        ensureCapacity(size + 1);
        System.arraycopy(data, index, data, index + 1, size - index);
        data[index] = element;
        size++;
        modCount++;
    }

    @Override
    public void addAll(int index, Object[] c) {
        checkPositionIndex(index);
        Objects.requireNonNull(c, "array");
        int n = c.length;
        if (n == 0) {
            return;
        }
        ensureCapacity(size + n);
        System.arraycopy(data, index, data, index + n, size - index);
        System.arraycopy(c, 0, data, index, n);
        size += n;
        modCount++;
    }

    @Override
    public Object get(int index) {
        checkElementIndex(index);
        return data[index];
    }

    @Override
    public Object remove(int index) {
        checkElementIndex(index);
        Object old = data[index];
        int tail = size - index - 1;
        if (tail > 0) {
            System.arraycopy(data, index + 1, data, index, tail);
        }
        data[--size] = null;
        modCount++;
        return old;
    }

    @Override
    public void set(int index, Object element) {
        checkElementIndex(index);
        data[index] = element;
    }

    @Override
    public int indexOf(Object o) {
        for (int i = 0; i < size; i++) {
            if (Objects.equals(o, data[i])) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Object[] toArray() {
        Object[] result = new Object[size];
        System.arraycopy(data, 0, result, 0, size);
        return result;
    }

    @Override
    public Iterator<Object> iterator() {
        return new Iterator<>() {
            private int cursor;
            private final int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return cursor < size;
            }

            @Override
            public Object next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                if (cursor >= size) {
                    throw new NoSuchElementException();
                }
                return data[cursor++];
            }
        };
    }
}
