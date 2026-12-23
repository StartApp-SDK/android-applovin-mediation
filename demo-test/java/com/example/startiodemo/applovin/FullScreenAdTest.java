package com.example.startiodemo.applovin;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.content.Intent;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.regex.Pattern;

/**
 * A Start.io interstitial and a Start.io rewarded ad served through MAX load, show, close with their close button and
 * return to the demo app, and the rewarded ad gives the reward before it is closed. The same source runs in
 * {@code :app-java} and {@code :app-compose}, by the button texts that both demo apps share. Runs only by hand on a
 * real phone with production ads (MAX usually does not call the adapter on an emulator or a test device,
 * {@code README.md}, section Testing); skipped without {@code -PFORCE_PRODUCTION_ADS=true}.
 */
@RunWith(AndroidJUnit4.class)
public class FullScreenAdTest {
    private static final String DEMO_LOG_TAG = "MainActivity";
    private static final String APPLOVIN_LOG_TAG = "AppLovinSdk";
    // the log line of the adapter for a test request: AGENTS.md, section 3
    private static final String TEST_REQUEST_LOG = "Test request by";
    private static final long INIT_TIMEOUT_MS = 60_000;
    private static final long LOAD_TIMEOUT_MS = 60_000;
    private static final long DISPLAY_TIMEOUT_MS = 30_000;
    // covers a video ad of up to about 1.5 minutes before its close button works
    private static final long CLOSE_TIMEOUT_MS = 120_000;
    private static final long POLL_MS = 1_000;

    private UiDevice device;
    private String appPackage;

    @Before
    public void setUp() {
        assumeTrue("needs -PFORCE_PRODUCTION_ADS=true",
                Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("forceProductionAds")));

        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        appPackage = InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName();
    }

    @Test
    public void interstitial() throws IOException {
        showAndClose("Interstitial", "loadInterstitial", false);
    }

    @Test
    public void rewarded() throws IOException {
        showAndClose("Rewarded", "loadRewarded", true);
    }

    private void showAndClose(@NonNull String format, @NonNull String logPrefix, boolean rewarded) throws IOException {
        shell("logcat -c");
        launchApp();

        UiObject2 button = waitForEnabledButton("Load " + format, INIT_TIMEOUT_MS, "AppLovin SDK not initialized");
        assertNotNull(button);
        click(button);

        UiObject2 show = waitForEnabledButton("Show " + format, LOAD_TIMEOUT_MS, null);
        if (show == null) {
            String log = log();
            if (log.contains(logPrefix + ": onAdLoadFailed")) {
                fail(format + " load failed: " + lineWith(log, logPrefix + ": onAdLoadFailed"));
            }
            if (log.contains(logPrefix + ": onAdLoaded")) {
                fail(format + " loaded, but not by the Start.io adapter: the demo app skipped it (another network of the"
                        + " MAX waterfall served it)");
            }
            fail(format + " not loaded after " + LOAD_TIMEOUT_MS + " ms");
        }
        assertTrue("no log line \"" + TEST_REQUEST_LOG + "\" of the adapter: MAX did not call the Start.io adapter",
                log().contains(TEST_REQUEST_LOG));

        click(show);
        waitForLog(logPrefix + ": onAdDisplayed", DISPLAY_TIMEOUT_MS, format + " not displayed");

        closeAd(logPrefix + ": onAdHidden", format);

        if (rewarded) {
            String log = log();
            int reward = log.indexOf(logPrefix + ": onUserRewarded");
            assertTrue(format + ": no onUserRewarded before onAdHidden",
                    reward >= 0 && reward < log.indexOf(logPrefix + ": onAdHidden"));
        }

        assertNotNull(format + ": the Load button is not enabled after the ad is closed", waitForEnabledButton("Load " + format, DISPLAY_TIMEOUT_MS, null));
    }

    /**
     * Taps the close button of the Start.io ad until the demo app logs {@code hiddenLog}. The close button is the
     * element {@code close-button-sw} of a display ad, or the image button at the end of a video ad; it does nothing
     * while the timer of the ad runs, so the tap repeats.
     */
    private void closeAd(@NonNull String hiddenLog, @NonNull String format) throws IOException {
        long deadline = SystemClock.elapsedRealtime() + CLOSE_TIMEOUT_MS;
        while (SystemClock.elapsedRealtime() <= deadline) {
            if (log().contains(hiddenLog)) {
                return;
            }

            UiObject2 close = findVisible(By.res("close-button-sw"));
            if (close == null) {
                close = findVisible(By.pkg(appPackage).clazz("android.widget.ImageButton"));
            }
            if (close != null) {
                click(close);
            }

            SystemClock.sleep(POLL_MS);
        }
        fail(format + " not closed with its close button after " + CLOSE_TIMEOUT_MS + " ms");
    }

    private void launchApp() {
        Context context = InstrumentationRegistry.getInstrumentation().getContext();
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(appPackage);
        if (intent == null) {
            fail("no launch intent for " + appPackage);
            return;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }

    /**
     * @param failure when not {@code null}, the test fails with it on a timeout; otherwise {@code null} is returned
     */
    @Nullable
    private UiObject2 waitForEnabledButton(@NonNull String text, long timeoutMs, @Nullable String failure) {
        // app-java shows the button texts in upper case; the words of a button text can be on two lines
        StringBuilder regex = new StringBuilder();
        for (String word : text.split(" ")) {
            regex.append(regex.length() == 0 ? "" : "\\s+").append(Pattern.quote(word));
        }
        BySelector selector = By.text(Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE));
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;
        while (SystemClock.elapsedRealtime() <= deadline) {
            UiObject2 button = clickableOf(device.findObject(selector));
            if (button != null && button.isEnabled()) {
                return button;
            }
            SystemClock.sleep(POLL_MS);
        }
        if (failure != null) {
            fail("\"" + text + "\" is not enabled after " + timeoutMs + " ms: " + failure);
        }
        return null;
    }

    /**
     * @return {@code view} or its nearest clickable ancestor: in app-compose the text of a button is a child node that
     * is enabled even when the button is not
     */
    @Nullable
    private static UiObject2 clickableOf(@Nullable UiObject2 view) {
        try {
            UiObject2 result = view;
            while (result != null && !result.isClickable()) {
                result = result.getParent();
            }
            return result;
        } catch (RuntimeException ex) {
            // the view went away during the walk (StaleObjectException); the caller retries
            return null;
        }
    }

    @Nullable
    private UiObject2 findVisible(@NonNull BySelector selector) {
        UiObject2 result = device.findObject(selector);
        return result != null && !result.getVisibleBounds().isEmpty() ? result : null;
    }

    private static void click(@NonNull UiObject2 view) {
        try {
            view.click();
        } catch (RuntimeException ex) {
            // the view went away between find and click (StaleObjectException); the caller retries or checks the log
        }
    }

    @SuppressWarnings("SameParameterValue")
    private void waitForLog(@NonNull String text, long timeoutMs, @NonNull String failure) throws IOException {
        long deadline = SystemClock.elapsedRealtime() + timeoutMs;
        while (SystemClock.elapsedRealtime() <= deadline) {
            if (log().contains(text)) {
                return;
            }
            SystemClock.sleep(POLL_MS);
        }
        fail(failure + " after " + timeoutMs + " ms: no log line \"" + text + "\"");
    }

    @NonNull
    private static String log() throws IOException {
        return shell("logcat -d -s " + DEMO_LOG_TAG + ":V " + APPLOVIN_LOG_TAG + ":V");
    }

    @NonNull
    private static String lineWith(@NonNull String log, @NonNull String text) {
        for (String line : log.split("\n")) {
            if (line.contains(text)) {
                return line.trim();
            }
        }
        return text;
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
