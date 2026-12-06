package ua.lab2.list;

public interface MyList extends Iterable<Object> {

    void add(Object e);

    void add(int index, Object element);

    void addAll(Object[] c);

    void addAll(int index, Object[] c);

    Object get(int index);

    Object remove(int index);

    void set(int index, Object element);

    int indexOf(Object o);

    int size();

    Object[] toArray();

    default boolean isEmpty() {
        return size() == 0;
    }

    default boolean contains(Object o) {
        return indexOf(o) >= 0;
    }
}
