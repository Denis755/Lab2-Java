package ua.lab2;

import ua.lab2.cache.LruCache;
import ua.lab2.list.MyArrayList;
import ua.lab2.list.MyLinkedList;
import ua.lab2.list.MyList;
import ua.lab2.set.MyLinkedHashSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.RandomAccess;
import java.util.function.Supplier;

public class AllTests {

    private static int passed;
    private static int failed;

    @FunctionalInterface
    interface Body {
        void run() throws Exception;
    }

    private static void test(String name, Body body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + name + " : " + t);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void eq(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void throwsEx(Class<? extends Throwable> type, Body body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    public static void main(String[] args) {
        listTests("MyArrayList", MyArrayList::new);
        listTests("MyLinkedList", MyLinkedList::new);
        test("MyArrayList implements RandomAccess, MyLinkedList does not", () -> {
            check(new MyArrayList() instanceof RandomAccess, "MyArrayList");
            check(!(new MyLinkedList() instanceof RandomAccess), "MyLinkedList");
        });
        test("MyArrayList grows beyond initial capacity", () -> {
            MyArrayList l = new MyArrayList(2);
            for (int i = 0; i < 1000; i++) {
                l.add(i);
            }
            eq(1000, l.size());
            eq(999, l.get(999));
            check(l.capacity() >= 1000, "capacity");
            l.trimToSize();
            eq(1000, l.capacity());
        });
        test("MyLinkedList first/last operations", () -> {
            MyLinkedList l = new MyLinkedList(new Object[]{2, 3});
            l.addFirst(1);
            eq(1, l.getFirst());
            eq(3, l.getLast());
            eq(1, l.removeFirst());
            eq(3, l.removeLast());
            eq("[2]", l.toString());
        });
        test("Lists with equal content are equal across implementations", () -> {
            MyList a = new MyArrayList(new Object[]{1, null, "x"});
            MyList b = new MyLinkedList(new Object[]{1, null, "x"});
            eq(a, b);
            eq(a.hashCode(), b.hashCode());
            b.set(2, "y");
            check(!a.equals(b), "different lists");
        });

        setTests();
        cacheTests();

        System.out.println();
        System.out.println("Tests passed: " + passed + ", failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void listTests(String name, Supplier<MyList> factory) {
        test(name + ": add / get / size", () -> {
            MyList l = factory.get();
            check(l.isEmpty(), "empty");
            l.add("a");
            l.add("b");
            eq(2, l.size());
            eq("a", l.get(0));
            eq("b", l.get(1));
        });
        test(name + ": add(index) at start, middle, end", () -> {
            MyList l = factory.get();
            l.add(0, "b");
            l.add(0, "a");
            l.add(2, "d");
            l.add(2, "c");
            eq("[a, b, c, d]", l.toString());
        });
        test(name + ": addAll and addAll(index)", () -> {
            MyList l = factory.get();
            l.addAll(new Object[]{1, 2, 5});
            l.addAll(2, new Object[]{3, 4});
            l.addAll(0, new Object[]{0});
            l.addAll(new Object[]{});
            eq("[0, 1, 2, 3, 4, 5]", l.toString());
        });
        test(name + ": remove returns element and shifts", () -> {
            MyList l = factory.get();
            l.addAll(new Object[]{"a", "b", "c", "d"});
            eq("a", l.remove(0));
            eq("d", l.remove(2));
            eq("b", l.remove(0));
            eq("[c]", l.toString());
            eq("c", l.remove(0));
            check(l.isEmpty(), "empty after removals");
        });
        test(name + ": set and indexOf (including null)", () -> {
            MyList l = factory.get();
            l.addAll(new Object[]{"a", null, "b", "a"});
            eq(0, l.indexOf("a"));
            eq(1, l.indexOf(null));
            eq(-1, l.indexOf("z"));
            l.set(1, "z");
            eq(1, l.indexOf("z"));
            check(l.contains("b"), "contains");
        });
        test(name + ": toArray returns independent copy", () -> {
            MyList l = factory.get();
            l.addAll(new Object[]{1, 2, 3});
            Object[] arr = l.toArray();
            eq("[1, 2, 3]", Arrays.toString(arr));
            arr[0] = 100;
            eq(1, l.get(0));
        });
        test(name + ": index out of bounds", () -> {
            MyList l = factory.get();
            l.add("a");
            throwsEx(IndexOutOfBoundsException.class, () -> l.get(1));
            throwsEx(IndexOutOfBoundsException.class, () -> l.get(-1));
            throwsEx(IndexOutOfBoundsException.class, () -> l.add(2, "x"));
            throwsEx(IndexOutOfBoundsException.class, () -> l.remove(1));
            throwsEx(IndexOutOfBoundsException.class, () -> l.set(5, "x"));
            throwsEx(IndexOutOfBoundsException.class, () -> l.addAll(3, new Object[]{1}));
        });
        test(name + ": iterator is fail-fast", () -> {
            MyList l = factory.get();
            l.addAll(new Object[]{1, 2, 3});
            Iterator<Object> it = l.iterator();
            it.next();
            l.add(4);
            throwsEx(ConcurrentModificationException.class, it::next);
        });
        test(name + ": 20000 random operations match java.util.ArrayList", () -> {
            Random rnd = new Random(42);
            MyList my = factory.get();
            List<Object> ref = new ArrayList<>();
            for (int step = 0; step < 20000; step++) {
                int op = rnd.nextInt(7);
                int v = rnd.nextInt(50);
                switch (op) {
                    case 0 -> {
                        my.add(v);
                        ref.add(v);
                    }
                    case 1 -> {
                        int i = rnd.nextInt(ref.size() + 1);
                        my.add(i, v);
                        ref.add(i, v);
                    }
                    case 2 -> {
                        int i = rnd.nextInt(ref.size() + 1);
                        Object[] arr = {v, v + 1, v + 2};
                        my.addAll(i, arr);
                        ref.addAll(i, Arrays.asList(arr));
                    }
                    case 3, 4 -> {
                        if (!ref.isEmpty()) {
                            int i = rnd.nextInt(ref.size());
                            eq(ref.remove(i), my.remove(i));
                        }
                    }
                    case 5 -> {
                        if (!ref.isEmpty()) {
                            int i = rnd.nextInt(ref.size());
                            my.set(i, v);
                            ref.set(i, v);
                        }
                    }
                    default -> eq(ref.indexOf(v), my.indexOf(v));
                }
                eq(ref.size(), my.size());
            }
            eq(Arrays.toString(ref.toArray()), Arrays.toString(my.toArray()));
        });
    }

    private static void setTests() {
        test("MyLinkedHashSet: no duplicates, insertion order kept", () -> {
            MyLinkedHashSet<String> s = new MyLinkedHashSet<>();
            check(s.add("c"), "add c");
            check(s.add("a"), "add a");
            check(s.add("b"), "add b");
            check(!s.add("a"), "duplicate a");
            eq(3, s.size());
            eq("[c, a, b]", s.toString());
        });
        test("MyLinkedHashSet: remove and re-add moves element to the end", () -> {
            MyLinkedHashSet<String> s = MyLinkedHashSet.of("a", "b", "c");
            check(s.remove("a"), "remove a");
            check(!s.remove("x"), "remove missing");
            s.add("a");
            eq("[b, c, a]", s.toString());
        });
        test("MyLinkedHashSet: supports null element", () -> {
            MyLinkedHashSet<String> s = new MyLinkedHashSet<>();
            check(s.add(null), "add null");
            check(!s.add(null), "add null twice");
            check(s.contains(null), "contains null");
            check(s.remove(null), "remove null");
            check(s.isEmpty(), "empty");
        });
        test("MyLinkedHashSet: colliding hash codes", () -> {
            MyLinkedHashSet<String> s = new MyLinkedHashSet<>();
            s.add("Aa");
            s.add("BB");
            eq("Aa".hashCode(), "BB".hashCode());
            eq(2, s.size());
            check(s.remove("Aa"), "remove Aa");
            check(s.contains("BB"), "BB still present");
        });
        test("MyLinkedHashSet: resize keeps all elements and order", () -> {
            MyLinkedHashSet<Integer> s = new MyLinkedHashSet<>(2, 0.75f);
            for (int i = 0; i < 10000; i++) {
                s.add(i * 7);
            }
            eq(10000, s.size());
            check(s.capacity() >= 10000 / 0.75, "capacity grew");
            int expected = 0;
            for (int x : s) {
                eq(expected, x);
                expected += 7;
            }
        });
        test("MyLinkedHashSet: iterator remove", () -> {
            MyLinkedHashSet<Integer> s = MyLinkedHashSet.of(1, 2, 3, 4, 5, 6);
            Iterator<Integer> it = s.iterator();
            while (it.hasNext()) {
                if (it.next() % 2 == 0) {
                    it.remove();
                }
            }
            eq("[1, 3, 5]", s.toString());
            throwsEx(IllegalStateException.class, it::remove);
        });
        test("MyLinkedHashSet: equals ignores order, hashCode consistent", () -> {
            MyLinkedHashSet<String> a = MyLinkedHashSet.of("x", "y", "z");
            MyLinkedHashSet<String> b = MyLinkedHashSet.of("z", "x", "y");
            eq(a, b);
            eq(a.hashCode(), b.hashCode());
        });
        test("MyLinkedHashSet: 20000 random operations match java.util.LinkedHashSet", () -> {
            Random rnd = new Random(7);
            MyLinkedHashSet<Integer> my = new MyLinkedHashSet<>();
            LinkedHashSet<Integer> ref = new LinkedHashSet<>();
            for (int step = 0; step < 20000; step++) {
                int v = rnd.nextInt(500);
                switch (rnd.nextInt(3)) {
                    case 0 -> eq(ref.add(v), my.add(v));
                    case 1 -> eq(ref.remove(v), my.remove(v));
                    default -> eq(ref.contains(v), my.contains(v));
                }
            }
            eq(ref.size(), my.size());
            eq(Arrays.toString(ref.toArray()), Arrays.toString(my.toArray()));
        });
    }

    private static void cacheTests() {
        test("LruCache: put / get / containsKey / remove", () -> {
            LruCache<String, Integer> c = new LruCache<>(10);
            c.put("a", 1);
            eq(1, c.get("a"));
            check(c.containsKey("a"), "contains a");
            eq(null, c.get("b"));
            eq(1, c.getAndPut("a", 2));
            eq(2, c.get("a"));
            check(c.remove("a"), "remove a");
            check(!c.remove("a"), "remove a twice");
            eq(0, c.size());
        });
        test("LruCache: null keys and values are rejected with NPE", () -> {
            LruCache<String, Integer> c = new LruCache<>(10);
            throwsEx(NullPointerException.class, () -> c.put(null, 1));
            throwsEx(NullPointerException.class, () -> c.put("a", null));
            throwsEx(NullPointerException.class, () -> c.get(null));
            throwsEx(NullPointerException.class, () -> c.containsKey(null));
            throwsEx(NullPointerException.class, () -> c.remove(null));
            throwsEx(NullPointerException.class, () -> c.putIfAbsent("a", null));
        });
        test("LruCache: evicts least recently used entry", () -> {
            LruCache<String, Integer> c = new LruCache<>(3);
            c.put("a", 1);
            c.put("b", 2);
            c.put("c", 3);
            c.get("a");
            c.put("d", 4);
            check(!c.containsKey("b"), "b evicted");
            check(c.containsKey("a") && c.containsKey("c") && c.containsKey("d"), "others kept");
            eq(3, c.size());
            eq(1L, c.stats().evictions());
        });
        test("LruCache: size never exceeds capacity", () -> {
            LruCache<Integer, Integer> c = new LruCache<>(100);
            for (int i = 0; i < 10000; i++) {
                c.put(i, i);
                check(c.size() <= 100, "size " + c.size());
            }
            eq(9900L, c.stats().evictions());
            check(c.containsKey(9999) && !c.containsKey(9899), "last 100 kept");
        });
        test("LruCache: entries expire after TTL", () -> {
            long[] now = {0};
            LruCache<String, String> c = new LruCache<>(10, 100, () -> now[0]);
            c.put("k", "v");
            now[0] = 99;
            eq("v", c.get("k"));
            now[0] = 100;
            eq(null, c.get("k"));
            eq(1L, c.stats().expirations());
        });
        test("LruCache: update renews TTL", () -> {
            long[] now = {0};
            LruCache<String, String> c = new LruCache<>(10, 100, () -> now[0]);
            c.put("k", "v1");
            now[0] = 80;
            c.put("k", "v2");
            now[0] = 150;
            eq("v2", c.get("k"));
        });
        test("LruCache: expired entries are purged before eviction", () -> {
            long[] now = {0};
            LruCache<String, Integer> c = new LruCache<>(2, 100, () -> now[0]);
            c.put("old", 1);
            now[0] = 50;
            c.put("fresh", 2);
            now[0] = 120;
            c.put("new", 3);
            check(c.containsKey("fresh"), "fresh kept");
            check(c.containsKey("new"), "new added");
            eq(0L, c.stats().evictions());
            eq(1L, c.stats().expirations());
        });
        test("LruCache: putIfAbsent and statistics", () -> {
            LruCache<String, Integer> c = new LruCache<>(5);
            check(c.putIfAbsent("a", 1), "first putIfAbsent");
            check(!c.putIfAbsent("a", 2), "second putIfAbsent");
            eq(1, c.get("a"));
            c.get("x");
            eq(1L, c.stats().hits());
            eq(1L, c.stats().misses());
            eq(0.5, c.stats().hitRate());
        });
        test("LruCache: illegal configuration", () -> {
            throwsEx(IllegalArgumentException.class, () -> new LruCache<String, String>(0));
            throwsEx(IllegalArgumentException.class, () -> new LruCache<String, String>(5, -1));
        });
    }
}
