package ua.lab2.list;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

public class MyLinkedList extends AbstractMyList {

    private static final class Node {
        Object item;
        Node prev;
        Node next;

        Node(Node prev, Object item, Node next) {
            this.prev = prev;
            this.item = item;
            this.next = next;
        }
    }

    private Node head;
    private Node tail;
    private int modCount;

    public MyLinkedList() {
    }

    @SuppressWarnings("this-escape")
    public MyLinkedList(Object[] c) {
        addAll(c);
    }

    private Node node(int index) {
        if (index < (size >> 1)) {
            Node x = head;
            for (int i = 0; i < index; i++) {
                x = x.next;
            }
            return x;
        }
        Node x = tail;
        for (int i = size - 1; i > index; i--) {
            x = x.prev;
        }
        return x;
    }

    private void linkLast(Object e) {
        Node l = tail;
        Node n = new Node(l, e, null);
        tail = n;
        if (l == null) {
            head = n;
        } else {
            l.next = n;
        }
        size++;
        modCount++;
    }

    private void linkBefore(Object e, Node succ) {
        Node pred = succ.prev;
        Node n = new Node(pred, e, succ);
        succ.prev = n;
        if (pred == null) {
            head = n;
        } else {
            pred.next = n;
        }
        size++;
        modCount++;
    }

    private Object unlink(Node x) {
        Object item = x.item;
        Node prev = x.prev;
        Node next = x.next;
        if (prev == null) {
            head = next;
        } else {
            prev.next = next;
        }
        if (next == null) {
            tail = prev;
        } else {
            next.prev = prev;
        }
        x.item = null;
        x.prev = null;
        x.next = null;
        size--;
        modCount++;
        return item;
    }

    @Override
    public void add(int index, Object element) {
        checkPositionIndex(index);
        if (index == size) {
            linkLast(element);
        } else {
            linkBefore(element, node(index));
        }
    }

    @Override
    public void addAll(int index, Object[] c) {
        checkPositionIndex(index);
        Objects.requireNonNull(c, "array");
        if (c.length == 0) {
            return;
        }
        Node succ = index == size ? null : node(index);
        Node pred = succ == null ? tail : succ.prev;
        for (Object o : c) {
            Node n = new Node(pred, o, null);
            if (pred == null) {
                head = n;
            } else {
                pred.next = n;
            }
            pred = n;
        }
        if (succ == null) {
            tail = pred;
        } else {
            pred.next = succ;
            succ.prev = pred;
        }
        size += c.length;
        modCount++;
    }

    @Override
    public Object get(int index) {
        checkElementIndex(index);
        return node(index).item;
    }

    @Override
    public Object remove(int index) {
        checkElementIndex(index);
        return unlink(node(index));
    }

    @Override
    public void set(int index, Object element) {
        checkElementIndex(index);
        node(index).item = element;
    }

    @Override
    public int indexOf(Object o) {
        int i = 0;
        for (Node x = head; x != null; x = x.next, i++) {
            if (Objects.equals(o, x.item)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Object[] toArray() {
        Object[] result = new Object[size];
        int i = 0;
        for (Node x = head; x != null; x = x.next) {
            result[i++] = x.item;
        }
        return result;
    }

    public void addFirst(Object e) {
        add(0, e);
    }

    public Object getFirst() {
        if (head == null) {
            throw new NoSuchElementException();
        }
        return head.item;
    }

    public Object getLast() {
        if (tail == null) {
            throw new NoSuchElementException();
        }
        return tail.item;
    }

    public Object removeFirst() {
        if (head == null) {
            throw new NoSuchElementException();
        }
        return unlink(head);
    }

    public Object removeLast() {
        if (tail == null) {
            throw new NoSuchElementException();
        }
        return unlink(tail);
    }

    @Override
    public Iterator<Object> iterator() {
        return new Iterator<>() {
            private Node next = head;
            private final int expectedModCount = modCount;

            @Override
            public boolean hasNext() {
                return next != null;
            }

            @Override
            public Object next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                if (next == null) {
                    throw new NoSuchElementException();
                }
                Object item = next.item;
                next = next.next;
                return item;
            }
        };
    }
}
