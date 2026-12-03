package hu.congressline.pcs.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PersistentTokenCacheTest {

    private static final String KEY = "series-1";
    private static final String TOKEN_VALUE = "token-value";
    private static final String SECOND_VALUE = "second";
    private static final String FRESH_KEY = "fresh";
    private static final String FRESH_VALUE = "new";

    @Test
    void constructor_withNonPositiveExpireMillis_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new PersistentTokenCache<String>(0L));
        assertThrows(IllegalArgumentException.class, () -> new PersistentTokenCache<String>(-1L));
    }

    @Test
    void putThenGet_returnsTheStoredToken() {
        PersistentTokenCache<String> cache = new PersistentTokenCache<>(10_000L);

        cache.put(KEY, TOKEN_VALUE);

        assertThat(cache.get(KEY)).isEqualTo(TOKEN_VALUE);
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void get_whenKeyMissing_returnsNull() {
        PersistentTokenCache<String> cache = new PersistentTokenCache<>(10_000L);

        assertThat(cache.get(KEY)).isNull();
    }

    @Test
    void put_whenKeyAlreadyExists_replacesValueWithoutGrowingSize() {
        PersistentTokenCache<String> cache = new PersistentTokenCache<>(10_000L);

        cache.put(KEY, "first");
        cache.put(KEY, SECOND_VALUE);

        assertThat(cache.get(KEY)).isEqualTo(SECOND_VALUE);
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void get_afterExpiry_returnsNullAndPurgesEntry() throws InterruptedException {
        PersistentTokenCache<String> cache = new PersistentTokenCache<>(20L);

        cache.put(KEY, TOKEN_VALUE);
        Thread.sleep(50);

        assertThat(cache.get(KEY)).isNull();
    }

    @Test
    void purge_removesExpiredEntriesButKeepsFreshOnes() throws InterruptedException {
        PersistentTokenCache<String> cache = new PersistentTokenCache<>(20L);

        cache.put("expired", "old");
        Thread.sleep(50);
        cache.put(FRESH_KEY, FRESH_VALUE);

        cache.purge();

        assertThat(cache.get(FRESH_KEY)).isEqualTo(FRESH_VALUE);
        assertThat(cache.size()).isEqualTo(1);
    }
}
