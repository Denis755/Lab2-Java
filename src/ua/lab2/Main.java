package ua.lab2;

import ua.lab2.cache.LruCache;
import ua.lab2.list.MyArrayList;
import ua.lab2.list.MyLinkedList;
import ua.lab2.list.MyList;
import ua.lab2.set.MyLinkedHashSet;

import java.util.Arrays;
import java.util.RandomAccess;

public class Main {

    public static void main(String[] args) {
        String part = args.length > 0 ? args[0] : "all";
        switch (part) {
            case "list" -> demoLists();
            case "set" -> demoSet();
            case "cache" -> demoCache();
            default -> {
                demoLists();
                demoSet();
                demoCache();
            }
        }
    }

    private static void demoLists() {
        System.out.println("========== 1. MyList: MyArrayList / MyLinkedList ==========");
        demoList(new MyArrayList());
        demoList(new MyLinkedList());
        MyList a = new MyArrayList(new Object[]{1, 2, 3});
        MyList b = new MyLinkedList(new Object[]{1, 2, 3});
        System.out.println("MyArrayList[1,2,3].equals(MyLinkedList[1,2,3]) = " + a.equals(b));
        System.out.println();
    }

    private static void demoList(MyList list) {
        String name = list.getClass().getSimpleName();
        System.out.println("--- " + name + " (RandomAccess: " + (list instanceof RandomAccess) + ") ---");
        list.add("A");
        list.add("B");
        list.add("C");
        System.out.println("add(A), add(B), add(C)          : " + list);
        list.add(1, "X");
        System.out.println("add(1, X)                       : " + list);
        list.addAll(new Object[]{"D", "E"});
        System.out.println("addAll([D, E])                  : " + list);
        list.addAll(2, new Object[]{"P", "Q"});
        System.out.println("addAll(2, [P, Q])               : " + list);
        System.out.println("get(3)                          : " + list.get(3));
        System.out.println("remove(0)                       : " + list.remove(0) + " -> " + list);
        list.set(0, "Z");
        System.out.println("set(0, Z)                       : " + list);
        System.out.println("indexOf(D) / indexOf(W)         : " + list.indexOf("D") + " / " + list.indexOf("W"));
        System.out.println("size()                          : " + list.size());
        System.out.println("toArray()                       : " + Arrays.toString(list.toArray()));
        try {
            list.get(100);
        } catch (IndexOutOfBoundsException e) {
            System.out.println("get(100)                        : " + e.getClass().getSimpleName()
                    + " (" + e.getMessage() + ")");
        }
    }

    private static void demoSet() {
        System.out.println("========== 2. MyLinkedHashSet ==========");
        MyLinkedHashSet<String> set = new MyLinkedHashSet<>();
        String[] words = {"kyiv", "lviv", "odesa", "kyiv", "dnipro", "lviv", "kharkiv"};
        for (String w : words) {
            System.out.printf("add(%-8s) -> %-5b %s%n", w, set.add(w), set);
        }
        System.out.println("size()             : " + set.size());
        System.out.println("contains(odesa)    : " + set.contains("odesa"));
        System.out.println("remove(lviv)       : " + set.remove("lviv") + " -> " + set);
        set.add("lviv");
        System.out.println("add(lviv) again    : " + set + "  (goes to the end)");
        MyLinkedHashSet<Integer> numbers = new MyLinkedHashSet<>();
        for (int i = 100; i > 0; i -= 3) {
            numbers.add(i);
        }
        System.out.println("34 numbers 100,97..: size=" + numbers.size() + ", capacity=" + numbers.capacity()
                + ", first 5 in order = " + Arrays.toString(Arrays.copyOf(numbers.toArray(), 5)));
        System.out.println("equals({a,b,c}, {c,b,a}) : "
                + MyLinkedHashSet.of("a", "b", "c").equals(MyLinkedHashSet.of("c", "b", "a")));
        System.out.println();
    }

    private static void demoCache() {
        System.out.println("========== 3. LruCache (capacity = 3, TTL = 1000 ms) ==========");
        long[] now = {0};
        LruCache<String, Integer> cache = new LruCache<>(3, 1000, () -> now[0]);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.put("c", 3);
        System.out.println("t=0    put a,b,c        : " + cache);
        System.out.println("t=0    get(a)           : " + cache.get("a") + " -> " + cache);
        cache.put("d", 4);
        System.out.println("t=0    put d (evict LRU): " + cache + "  b evicted");
        System.out.println("t=0    get(b)           : " + cache.get("b"));
        now[0] = 600;
        cache.put("c", 30);
        System.out.println("t=600  put c=30         : " + cache);
        now[0] = 1100;
        System.out.println("t=1100 get(a)           : " + cache.get("a") + "  (expired)");
        System.out.println("t=1100 size()           : " + cache.size() + " -> " + cache);
        System.out.println("t=1100 putIfAbsent(c,0) : " + cache.putIfAbsent("c", 0));
        try {
            cache.put("e", null);
        } catch (NullPointerException e) {
            System.out.println("put(e, null)            : NullPointerException (" + e.getMessage() + ")");
        }
        try {
            cache.get(null);
        } catch (NullPointerException e) {
            System.out.println("get(null)               : NullPointerException (" + e.getMessage() + ")");
        }
        System.out.println("stats                   : " + cache.stats());
    }
}
