package ua.lab2.list;

import java.util.Iterator;
import java.util.Objects;

public abstract class AbstractMyList implements MyList {

    protected int size;

    @Override
    public int size() {
        return size;
    }

    protected void checkElementIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
    }

    protected void checkPositionIndex(int index) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        }
    }

    @Override
    public void add(Object e) {
        add(size, e);
    }

    @Override
    public void addAll(Object[] c) {
        addAll(size, c);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MyList other) || other.size() != size) {
            return false;
        }
        Iterator<Object> a = iterator();
        Iterator<Object> b = other.iterator();
        while (a.hasNext()) {
            if (!Objects.equals(a.next(), b.next())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int hashCode() {
        int h = 1;
        for (Object e : this) {
            h = 31 * h + Objects.hashCode(e);
        }
        return h;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        Iterator<Object> it = iterator();
        while (it.hasNext()) {
            Object e = it.next();
            sb.append(e == this ? "(this list)" : e);
            if (it.hasNext()) {
                sb.append(", ");
            }
        }
        return sb.append(']').toString();
    }
}
