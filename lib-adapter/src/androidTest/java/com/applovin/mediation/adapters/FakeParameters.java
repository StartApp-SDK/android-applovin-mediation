package com.applovin.mediation.adapters;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.applovin.mediation.MaxAdFormat;
import com.applovin.mediation.adapter.parameters.MaxAdapterInitializationParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterResponseParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterSignalCollectionParameters;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/**
 * Parameters of MAX for tests; a proxy, so that it does not depend on the methods that an AppLovin SDK version adds
 * to the interface.
 */
final class FakeParameters {
    private FakeParameters() {
    }

    /**
     * @param results the result of each method by its name
     * @return parameters whose methods return {@code results}, and the default value of their type for any other
     * method
     */
    @NonNull
    static MaxAdapterParameters create(@NonNull Map<String, Object> results) {
        return create(MaxAdapterParameters.class, results);
    }

    @NonNull
    static <T extends MaxAdapterParameters> T create(@NonNull Class<T> type, @NonNull Map<String, Object> results) {
        return type.cast(Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> results.containsKey(method.getName())
                        ? results.get(method.getName())
                        : defaultValue(method.getReturnType())
        ));
    }

    /**
     * The parameters of a Start.io network in a MAX ad unit, valid by default: the server parameters with the class of
     * the adapter and an app ID, a placement ID and a valid {@code minCPM}; no privacy settings, MAX test mode off.
     */
    static final class Builder {
        private final Bundle serverParameters = new Bundle();
        private final Bundle customParameters = new Bundle();
        private final Map<String, Object> results = new HashMap<>();

        Builder() {
            serverParameters.putString("adapter_class", StartIoMediationAdapter.class.getName());
            serverParameters.putString("app_id", "200000000");
            serverParameters.putString("network_name", "Start.io");
            customParameters.putDouble("minCPM", 1.5);
            results.put("getAdUnitId", "max-ad-unit");
            results.put("getThirdPartyAdPlacementId", "start-io-ad-unit");
            results.put("getServerParameters", serverParameters);
            results.put("getCustomParameters", customParameters);
        }

        @NonNull
        Builder serverParameter(@NonNull String key, @Nullable String value) {
            serverParameters.putString(key, value);
            return this;
        }

        @NonNull
        Builder withoutServerParameter(@NonNull String key) {
            serverParameters.remove(key);
            return this;
        }

        @NonNull
        Builder customParameter(@NonNull String key, @Nullable String value) {
            customParameters.putString(key, value);
            return this;
        }

        @NonNull
        Builder customParameter(@NonNull String key, double value) {
            customParameters.putDouble(key, value);
            return this;
        }

        @NonNull
        Builder withoutCustomParameter(@NonNull String key) {
            customParameters.remove(key);
            return this;
        }

        /**
         * @param name the name of a method of the parameters, for example {@code getThirdPartyAdPlacementId}
         */
        @NonNull
        Builder result(@NonNull String name, @Nullable Object value) {
            results.put(name, value);
            return this;
        }

        @NonNull
        MaxAdapterResponseParameters response() {
            return create(MaxAdapterResponseParameters.class, new HashMap<>(results));
        }

        @NonNull
        MaxAdapterInitializationParameters initialization() {
            return create(MaxAdapterInitializationParameters.class, new HashMap<>(results));
        }

        @NonNull
        MaxAdapterSignalCollectionParameters signalCollection(@NonNull MaxAdFormat format) {
            Map<String, Object> signalResults = new HashMap<>(results);
            signalResults.put("getAdFormat", format);
            return create(MaxAdapterSignalCollectionParameters.class, signalResults);
        }
    }

    @Nullable
    private static Object defaultValue(@NonNull Class<?> type) {
        if (type == boolean.class) {
            return false;
        } else if (type == int.class) {
            return 0;
        } else if (type == long.class) {
            return 0L;
        } else if (type == float.class) {
            return 0f;
        } else if (type == double.class) {
            return 0d;
        } else if (type == short.class) {
            return (short) 0;
        } else if (type == byte.class) {
            return (byte) 0;
        } else if (type == char.class) {
            return (char) 0;
        }

        return null;
    }
}
