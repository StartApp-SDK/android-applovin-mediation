package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;

import android.os.SystemClock;

import androidx.annotation.NonNull;

import com.applovin.mediation.adapter.MaxAdapterError;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Listeners of MAX for tests that record each call of the adapter; a proxy, so that it does not depend on the methods
 * that an AppLovin SDK version adds to the listener interfaces.
 */
final class ListenerRecorder {
    /**
     * A call of a listener method.
     */
    static final class Call {
        @NonNull
        final String method;
        @NonNull
        final List<Object> args;

        Call(@NonNull String method, @NonNull List<Object> args) {
            this.method = method;
            this.args = args;
        }

        @NonNull
        @Override
        public String toString() {
            return method + args;
        }
    }

    private final List<Call> calls = new ArrayList<>();

    /**
     * @return a listener of {@code type} whose calls this recorder records
     */
    @NonNull
    <T> T listener(@NonNull Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                switch (method.getName()) {
                    case "equals":
                        return proxy == args[0];
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    default:
                        return type.getSimpleName() + " of ListenerRecorder";
                }
            }

            synchronized (calls) {
                calls.add(new Call(method.getName(), args != null ? Arrays.asList(args) : Collections.emptyList()));
                calls.notifyAll();
            }
            return null;
        }));
    }

    @NonNull
    List<Call> calls() {
        synchronized (calls) {
            return new ArrayList<>(calls);
        }
    }

    /**
     * @return the calls after there are at least {@code count} of them, or after {@code timeoutMs}
     */
    @NonNull
    List<Call> awaitCalls(int count, long timeoutMs) throws InterruptedException {
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;

        synchronized (calls) {
            long left;
            while (calls.size() < count && (left = deadline - SystemClock.elapsedRealtime()) > 0) {
                calls.wait(left);
            }

            return new ArrayList<>(calls);
        }
    }

    /**
     * Asserts that the listener got exactly one call, of {@code method} with an error of {@code errorCode}.
     */
    void assertOnlyError(@NonNull String method, int errorCode) {
        List<Call> recorded = calls();
        assertEquals(recorded.toString(), 1, recorded.size());
        assertEquals(method, recorded.get(0).method);
        assertEquals(errorCode, ((MaxAdapterError) recorded.get(0).args.get(0)).getCode());
    }
}
