package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.applovin.mediation.adapter.MaxAdapter;
import com.applovin.mediation.adapter.MaxAdapterError;
import com.applovin.mediation.adapter.listeners.MaxInterstitialAdapterListener;
import com.applovin.sdk.AppLovinSdk;
import com.startapp.sdk.adsbase.StartAppSDK;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.Map;

/**
 * The initialization of the Start.io SDK by the adapter, driven as MAX drives it (see
 * {@link AdapterConfigurationTest}). The Start.io SDK requests its metadata from the servers of Start.io when it
 * initializes, so the test runs only by hand, with the instrumentation argument {@code startIoInit=true}, and is
 * skipped without it. The results do not depend on the answer of the servers: the Start.io SDK calls the callback of
 * its initialization also when the request fails. A show without a loaded ad initializes the Start.io SDK, as a load
 * does, but requests no ad. Each test starts with empty app data (orchestrator, {@code clearPackageData}).
 */
@RunWith(AndroidJUnit4.class)
public class AdapterInitializationTest {
    private static final long INIT_TIMEOUT_MS = 30_000;

    @Rule
    public final ActivityScenarioRule<TestActivity> activityRule = new ActivityScenarioRule<>(TestActivity.class);

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Before
    public void requireArgument() {
        assumeTrue("needs the instrumentation argument startIoInit=true",
                Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("startIoInit")));
    }

    @Test
    public void initializeTwice_bothComplete() throws InterruptedException {
        ListenerRecorder first = initialize(new FakeParameters.Builder());
        ListenerRecorder second = initialize(new FakeParameters.Builder());

        assertInitialized(first);
        assertInitialized(second);
    }

    @Test
    public void initializeAfterInitializationCompleted_completes() throws InterruptedException {
        assertInitialized(initialize(new FakeParameters.Builder()));

        ListenerRecorder later = initialize(new FakeParameters.Builder());

        // completes before initialize() returns
        assertEquals(later.calls().toString(), 1, later.calls().size());
        assertInitialized(later);
    }

    @Test
    public void initializeAfterShow_completes() throws InterruptedException {
        ListenerRecorder show = showWithoutAd(new FakeParameters.Builder());
        ListenerRecorder initialize = initialize(new FakeParameters.Builder());

        show.assertOnlyError("onInterstitialAdDisplayFailed", MaxAdapterError.INTERNAL_ERROR.getCode());
        assertInitialized(initialize);
    }

    @Test
    public void privacy_copiedOnEveryCall() throws InterruptedException {
        assertInitialized(initialize(new FakeParameters.Builder()
                .result("hasUserConsent", true)
                .result("isDoNotSell", false)));
        assertExtras(true, false);

        showWithoutAd(new FakeParameters.Builder()
                .result("hasUserConsent", false)
                .result("isDoNotSell", true));
        assertExtras(false, true);
    }

    @Test
    public void otherAppId_invalidConfiguration_privacyNotCopied() throws InterruptedException {
        assertInitialized(initialize(new FakeParameters.Builder()
                .result("hasUserConsent", true)
                .result("isDoNotSell", false)));

        ListenerRecorder show = showWithoutAd(new FakeParameters.Builder()
                .serverParameter("app_id", "200000001")
                .result("hasUserConsent", false)
                .result("isDoNotSell", true));

        show.assertOnlyError("onInterstitialAdDisplayFailed", MaxAdapterError.INVALID_CONFIGURATION.getCode());
        assertExtras(true, false);
    }

    @NonNull
    private ListenerRecorder initialize(@NonNull FakeParameters.Builder parameters) {
        ListenerRecorder recorder = new ListenerRecorder();
        onMainThread(activity -> newAdapter().initialize(parameters.initialization(), activity,
                recorder.listener(MaxAdapter.OnCompletionListener.class)));
        return recorder;
    }

    @NonNull
    private ListenerRecorder showWithoutAd(@NonNull FakeParameters.Builder parameters) {
        ListenerRecorder recorder = new ListenerRecorder();
        onMainThread(activity -> newAdapter().showInterstitialAd(parameters.response(), activity,
                recorder.listener(MaxInterstitialAdapterListener.class)));
        return recorder;
    }

    /**
     * Asserts that {@code recorder} gets exactly one call, {@code onCompletion(INITIALIZED_SUCCESS)}.
     */
    private static void assertInitialized(@NonNull ListenerRecorder recorder) throws InterruptedException {
        List<ListenerRecorder.Call> calls = recorder.awaitCalls(1, INIT_TIMEOUT_MS);
        assertEquals(calls.toString(), 1, calls.size());
        assertEquals("onCompletion", calls.get(0).method);
        assertEquals(MaxAdapter.InitializationStatus.INITIALIZED_SUCCESS, calls.get(0).args.get(0));
    }

    private void assertExtras(boolean medPas, boolean medCcpa) {
        Map<String, ?> extras = StartAppSDK.getExtras(context).getAll();
        assertEquals(medPas, extras.get("medPas"));
        assertEquals(medCcpa, extras.get("medCCPA"));
    }

    @NonNull
    private StartIoMediationAdapter newAdapter() {
        return new StartIoMediationAdapter(AppLovinSdk.getInstance(context));
    }

    private void onMainThread(@NonNull ActivityScenario.ActivityAction<TestActivity> action) {
        activityRule.getScenario().onActivity(action);
    }
}
