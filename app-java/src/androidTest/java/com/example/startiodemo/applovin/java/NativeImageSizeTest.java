package com.example.startiodemo.applovin.java;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The image sizes that the adapter passes to the Start.io SDK for a native ad are the sizes of the custom parameters
 * of the MAX native ad unit, given to the test as the instrumentation arguments {@code iconSize} and
 * {@code mainImageSize} ({@code WxH}). Runs only on a real device with production ads (MAX usually does not call
 * the adapter on an emulator or a test device, {@code README.md}, section Testing); skipped without the arguments or
 * without {@code -PFORCE_PRODUCTION_ADS=true}.
 */
@RunWith(AndroidJUnit4.class)
public class NativeImageSizeTest {
    private static final String ADAPTER_LOG_TAG = "StartIoMediationAdapter";
    private static final Pattern SIZE_LOG = Pattern.compile("loadNativeAd: icon (\\S+), main image (\\S+)$");
    private static final long INIT_TIMEOUT_MS = 60_000;
    private static final long LOAD_TIMEOUT_MS = 60_000;
    private static final long POLL_MS = 500;

    @Test
    public void nativeImageSizes() throws IOException {
        Bundle arguments = InstrumentationRegistry.getArguments();
        String iconSize = arguments.getString("iconSize");
        String mainImageSize = arguments.getString("mainImageSize");
        assumeTrue("needs the instrumentation arguments iconSize and mainImageSize",
                iconSize != null && mainImageSize != null);
        assumeTrue("needs -PFORCE_PRODUCTION_ADS=true", BuildConfig.FORCE_PRODUCTION_ADS);

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            waitForEnabledLoadNative(scenario);

            shell("logcat -c");
            scenario.onActivity(activity -> activity.findViewById(R.id.load_native).performClick());

            Matcher matcher = waitForSizeLog();
            assertEquals("icon size", iconSize, matcher.group(1));
            assertEquals("main image size", mainImageSize, matcher.group(2));
        }
    }

    private static void waitForEnabledLoadNative(@NonNull ActivityScenario<MainActivity> scenario) {
        long deadline = SystemClock.elapsedRealtime() + INIT_TIMEOUT_MS;
        boolean[] enabled = {false};
        while (true) {
            scenario.onActivity(activity -> enabled[0] = activity.findViewById(R.id.load_native).isEnabled());
            if (enabled[0]) {
                return;
            }
            if (SystemClock.elapsedRealtime() > deadline) {
                fail("the native Load button is not enabled after " + INIT_TIMEOUT_MS + " ms: AppLovin SDK not initialized");
            }
            SystemClock.sleep(POLL_MS);
        }
    }

    @NonNull
    private static Matcher waitForSizeLog() throws IOException {
        long deadline = SystemClock.elapsedRealtime() + LOAD_TIMEOUT_MS;
        while (SystemClock.elapsedRealtime() <= deadline) {
            Matcher matcher = findSizeLog(shell("logcat -d -s " + ADAPTER_LOG_TAG + ":V"));
            if (matcher != null) {
                return matcher;
            }
            SystemClock.sleep(POLL_MS);
        }
        fail("no log line \"loadNativeAd: icon ...\" of " + ADAPTER_LOG_TAG + " after " + LOAD_TIMEOUT_MS
                + " ms: MAX did not call the adapter (an emulator, Start.io not in the waterfall), or the adapter rejected"
                + " the ad unit settings (see its other log lines)");
        throw new AssertionError();
    }

    @Nullable
    private static Matcher findSizeLog(@NonNull String log) {
        for (String line : log.split("\n")) {
            Matcher matcher = SIZE_LOG.matcher(line.trim());
            if (matcher.find()) {
                return matcher;
            }
        }
        return null;
    }

    @NonNull
    private static String shell(@NonNull String command) throws IOException {
        ParcelFileDescriptor descriptor = InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand(command);
        StringBuilder result = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ParcelFileDescriptor.AutoCloseInputStream(descriptor)))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line).append('\n');
            }
        }
        return result.toString();
    }
}
