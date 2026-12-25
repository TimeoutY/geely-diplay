package com.shilapi.xcertplay.platform;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Kotlin's two-argument {@code Map.remove} is the API 24 default method.
 * {@link ConcurrentHashMap#remove(Object, Object)} itself has been on Android since API 1.
 */
public final class ConcurrentMapCompat {
    private ConcurrentMapCompat() {}

    public static boolean remove(ConcurrentHashMap<?, ?> map, Object key, Object value) {
        return map.remove(key, value);
    }
}
