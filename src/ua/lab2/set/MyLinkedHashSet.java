package ua.lab2.set;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

public class MyLinkedHashSet<E> implements Iterable<E> {

    private static final int DEFAULT_CAPACITY = 16;
    private static final float DEFAULT_LOAD_FACTOR = 0.75f;
    private static final int MAX_CAPACITY = 1 << 30;

    private static final class Entry<E> {
        final E value;
        final int hash;
        Entry<E> nextInBucket;
        Entry<E> before;
        Entry<E> after;

        Entry(E value, int hash, Entry<E> nextInBucket) {
            this.value = value;
            this.hash = hash;
            this.nextInBucket = nextInBucket;
        }
    }

    private Entry<E>[] table;
    private Entry<E> head;
    private Entry<E> tail;
    private int size;
    private int threshold;
    private int modCount;
    private final float loadFactor;

    public MyLinkedHashSet() {
        this(DEFAULT_CAPACITY, DEFAULT_LOAD_FACTOR);
    }

    public MyLinkedHashSet(int initialCapacity, float loadFactor) {
        if (initialCapacity < 0) {
            throw new IllegalArgumentException("Illegal capacity: " + initialCapacity);
        }
        if (!(loadFactor > 0)) {
            throw new IllegalArgumentException("Illegal load factor: " + loadFactor);
        }
        this.loadFactor = loadFactor;
        int capacity = tableSizeFor(Math.max(initialCapacity, 1));
        table = newTable(capacity);
        threshold = (int) (capacity * loadFactor);
    }

    @SafeVarargs
    public static <E> MyLinkedHashSet<E> of(E... elements) {
        MyLinkedHashSet<E> set = new MyLinkedHashSet<>();
        for (E e : elements) {
            set.add(e);
        }
        return set;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <E> Entry<E>[] newTable(int capacity) {
        return (Entry<E>[]) new Entry[capacity];
    }

    private static int tableSizeFor(int c) {
        int n = 1;
        while (n < c && n < MAX_CAPACITY) {
            n <<= 1;
        }
        return n;
    }

    private static int hash(Object o) {
        int h = Objects.hashCode(o);
        return h ^ (h >>> 16);
    }

    private static int indexFor(int hash, int length) {
        return hash & (length - 1);
    }

    private Entry<E> find(Object o) {
        int h = hash(o);
        for (Entry<E> e = table[indexFor(h, table.length)]; e != null; e = e.nextInBucket) {
            if (e.hash == h && Objects.equals(e.value, o)) {
                return e;
            }
        }
        return null;
    }

    public boolean add(E element) {
        if (find(element) != null) {
            return false;
        }
        if (size >= threshold) {
            resize();
        }
        int h = hash(element);
        int i = indexFor(h, table.length);
        Entry<E> e = new Entry<>(element, h, table[i]);
        table[i] = e;
        if (tail == null) {
            head = e;
        } else {
            tail.after = e;
            e.before = tail;
        }
        tail = e;
        size++;
        modCount++;
        return true;
    }

    public boolean contains(Object o) {
        return find(o) != null;
    }

    public boolean remove(Object o) {
        int h = hash(o);
        int i = indexFor(h, table.length);
        Entry<E> prev = null;
        for (Entry<E> e = table[i]; e != null; prev = e, e = e.nextInBucket) {
            if (e.hash == h && Objects.equals(e.value, o)) {
                if (prev == null) {
                    table[i] = e.nextInBucket;
                } else {
                    prev.nextInBucket = e.nextInBucket;
                }
                unlinkOrder(e);
                size--;
                modCount++;
                return true;
            }
        }
        return false;
    }

    private void unlinkOrder(Entry<E> e) {
        if (e.before == null) {
            head = e.after;
        } else {
            e.before.after = e.after;
        }
        if (e.after == null) {
            tail = e.before;
        } else {
            e.after.before = e.before;
        }
        e.before = null;
        e.after = null;
    }

    private void resize() {
        if (table.length >= MAX_CAPACITY) {
            threshold = Integer.MAX_VALUE;
            return;
        }
        int newCapacity = table.length << 1;
        Entry<E>[] newTable = newTable(newCapacity);
        for (Entry<E> e = head; e != null; e = e.after) {
            int i = indexFor(e.hash, newCapacity);
            e.nextInBucket = newTable[i];
            newTable[i] = e;
        }
        table = newTable;
        threshold = (int) (newCapacity * loadFactor);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void clear() {
        for (int i = 0; i < table.length; i++) {
            table[i] = null;
        }
        head = null;
        tail = null;
        size = 0;
        modCount++;
    }

    public int capacity() {
        return table.length;
    }

    public Object[] toArray() {
        Object[] result = new Object[size];
        int i = 0;
        for (Entry<E> e = head; e != null; e = e.after) {
            result[i++] = e.value;
        }
        return result;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Entry<E> next = head;
            private Entry<E> lastReturned;
            private int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return next != null;
            }

            @Override
            public E next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                if (next == null) {
                    throw new NoSuchElementException();
                }
                lastReturned = next;
                next = next.after;
                return lastReturned.value;
            }

            @Override
            public void remove() {
                if (lastReturned == null) {
                    throw new IllegalStateException();
                }
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                MyLinkedHashSet.this.remove(lastReturned.value);
                lastReturned = null;
                expectedModCount = modCount;
            }
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MyLinkedHashSet<?> other) || other.size != size) {
            return false;
        }
        for (Entry<E> e = head; e != null; e = e.after) {
            if (!other.contains(e.value)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int h = 0;
        for (Entry<E> e = head; e != null; e = e.after) {
            h += Objects.hashCode(e.value);
        }
        return h;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (Entry<E> e = head; e != null; e = e.after) {
            sb.append(e.value == this ? "(this set)" : e.value);
            if (e.after != null) {
                sb.append(", ");
            }
        }
        return sb.append(']').toString();
    }
}
