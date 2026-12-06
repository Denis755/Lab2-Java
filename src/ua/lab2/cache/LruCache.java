package ua.lab2.cache;

import java.util.Objects;
import java.util.function.LongSupplier;

public class LruCache<K, V> implements Cache<K, V> {

    private static final class Node<K, V> {
        final K key;
        final int hash;
        V value;
        long expiresAt;
        Node<K, V> nextInBucket;
        Node<K, V> prev;
        Node<K, V> next;

        Node(K key, int hash, V value, long expiresAt) {
            this.key = key;
            this.hash = hash;
            this.value = value;
            this.expiresAt = expiresAt;
        }
    }

    private final int capacity;
    private final long ttlMillis;
    private final LongSupplier clock;
    private final Node<K, V>[] table;

    private Node<K, V> eldest;
    private Node<K, V> youngest;
    private int size;

    private long hits;
    private long misses;
    private long puts;
    private long evictions;
    private long expirations;

    public LruCache(int capacity) {
        this(capacity, 0, System::currentTimeMillis);
    }

    public LruCache(int capacity, long ttlMillis) {
        this(capacity, ttlMillis, System::currentTimeMillis);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public LruCache(int capacity, long ttlMillis, LongSupplier clock) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive: " + capacity);
        }
        if (ttlMillis < 0) {
            throw new IllegalArgumentException("TTL must not be negative: " + ttlMillis);
        }
        this.capacity = capacity;
        this.ttlMillis = ttlMillis;
        this.clock = Objects.requireNonNull(clock, "clock");
        int buckets = 1;
        while (buckets < capacity * 4 / 3 + 1) {
            buckets <<= 1;
        }
        this.table = (Node<K, V>[]) new Node[buckets];
    }

    private static int hash(Object key) {
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    private int indexFor(int hash) {
        return hash & (table.length - 1);
    }

    private long expiryFromNow() {
        return ttlMillis == 0 ? Long.MAX_VALUE : clock.getAsLong() + ttlMillis;
    }

    private boolean isExpired(Node<K, V> n) {
        return n.expiresAt != Long.MAX_VALUE && clock.getAsLong() >= n.expiresAt;
    }

    private Node<K, V> find(K key, int h) {
        for (Node<K, V> n = table[indexFor(h)]; n != null; n = n.nextInBucket) {
            if (n.hash == h && n.key.equals(key)) {
                return n;
            }
        }
        return null;
    }

    private Node<K, V> findAlive(K key) {
        Node<K, V> n = find(key, hash(key));
        if (n != null && isExpired(n)) {
            removeNode(n);
            expirations++;
            return null;
        }
        return n;
    }

    private void linkYoungest(Node<K, V> n) {
        n.prev = youngest;
        n.next = null;
        if (youngest == null) {
            eldest = n;
        } else {
            youngest.next = n;
        }
        youngest = n;
    }

    private void unlinkOrder(Node<K, V> n) {
        if (n.prev == null) {
            eldest = n.next;
        } else {
            n.prev.next = n.next;
        }
        if (n.next == null) {
            youngest = n.prev;
        } else {
            n.next.prev = n.prev;
        }
        n.prev = null;
        n.next = null;
    }

    private void touch(Node<K, V> n) {
        if (n != youngest) {
            unlinkOrder(n);
            linkYoungest(n);
        }
    }

    private void removeNode(Node<K, V> target) {
        int i = indexFor(target.hash);
        Node<K, V> prev = null;
        for (Node<K, V> n = table[i]; n != null; prev = n, n = n.nextInBucket) {
            if (n == target) {
                if (prev == null) {
                    table[i] = n.nextInBucket;
                } else {
                    prev.nextInBucket = n.nextInBucket;
                }
                break;
            }
        }
        unlinkOrder(target);
        size--;
    }

    public int purgeExpired() {
        int removed = 0;
        Node<K, V> n = eldest;
        while (n != null) {
            Node<K, V> next = n.next;
            if (isExpired(n)) {
                removeNode(n);
                expirations++;
                removed++;
            }
            n = next;
        }
        return removed;
    }

    private void makeRoom() {
        if (size < capacity) {
            return;
        }
        purgeExpired();
        if (size >= capacity) {
            removeNode(eldest);
            evictions++;
        }
    }

    private void insert(K key, V value) {
        makeRoom();
        int h = hash(key);
        Node<K, V> n = new Node<>(key, h, value, expiryFromNow());
        int i = indexFor(h);
        n.nextInBucket = table[i];
        table[i] = n;
        linkYoungest(n);
        size++;
    }

    @Override
    public V get(K key) {
        Objects.requireNonNull(key, "key");
        Node<K, V> n = findAlive(key);
        if (n == null) {
            misses++;
            return null;
        }
        hits++;
        touch(n);
        return n.value;
    }

    @Override
    public void put(K key, V value) {
        getAndPut(key, value);
    }

    @Override
    public V getAndPut(K key, V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        puts++;
        Node<K, V> n = findAlive(key);
        if (n != null) {
            V old = n.value;
            n.value = value;
            n.expiresAt = expiryFromNow();
            touch(n);
            return old;
        }
        insert(key, value);
        return null;
    }

    @Override
    public boolean putIfAbsent(K key, V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        if (findAlive(key) != null) {
            return false;
        }
        puts++;
        insert(key, value);
        return true;
    }

    @Override
    public boolean remove(K key) {
        Objects.requireNonNull(key, "key");
        Node<K, V> n = findAlive(key);
        if (n == null) {
            return false;
        }
        removeNode(n);
        return true;
    }

    @Override
    public boolean containsKey(K key) {
        Objects.requireNonNull(key, "key");
        return findAlive(key) != null;
    }

    @Override
    public int size() {
        purgeExpired();
        return size;
    }

    @Override
    public int capacity() {
        return capacity;
    }

    @Override
    public void clear() {
        for (int i = 0; i < table.length; i++) {
            table[i] = null;
        }
        eldest = null;
        youngest = null;
        size = 0;
    }

    @Override
    public CacheStats stats() {
        return new CacheStats(hits, misses, puts, evictions, expirations);
    }

    @Override
    public String toString() {
        purgeExpired();
        StringBuilder sb = new StringBuilder("{");
        for (Node<K, V> n = eldest; n != null; n = n.next) {
            sb.append(n.key).append('=').append(n.value);
            if (n.next != null) {
                sb.append(", ");
            }
        }
        return sb.append('}').toString();
    }
}
