package ua.lab2.cache;

public interface Cache<K, V> {

    V get(K key);

    void put(K key, V value);

    V getAndPut(K key, V value);

    boolean putIfAbsent(K key, V value);

    boolean remove(K key);

    boolean containsKey(K key);

    int size();

    int capacity();

    void clear();

    CacheStats stats();
}
