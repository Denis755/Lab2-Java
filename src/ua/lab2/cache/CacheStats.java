package ua.lab2.cache;

public record CacheStats(long hits, long misses, long puts, long evictions, long expirations) {

    public double hitRate() {
        long total = hits + misses;
        return total == 0 ? 0.0 : (double) hits / total;
    }

    @Override
    public String toString() {
        return String.format(java.util.Locale.ROOT, "hits=%d, misses=%d, puts=%d, evictions=%d, expirations=%d, hitRate=%.2f",
                hits, misses, puts, evictions, expirations, hitRate());
    }
}
