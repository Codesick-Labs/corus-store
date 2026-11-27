package com.aurora.store.data.tv;

import com.aurora.gplayapi.data.models.AuthData;
import com.aurora.gplayapi.data.providers.HeaderProvider;

import java.util.Map;

/**
 * Java bridge for gplayapi's Kotlin-internal HeaderProvider. The generated JVM
 * member is public, so Java can call it without reflecting into the library.
 */
public final class CorusHeaderProviderBridge {

    private CorusHeaderProviderBridge() {
    }

    public static Map<String, String> defaultHeaders(AuthData authData) {
        return HeaderProvider.INSTANCE.getDefaultHeaders(authData);
    }
}
