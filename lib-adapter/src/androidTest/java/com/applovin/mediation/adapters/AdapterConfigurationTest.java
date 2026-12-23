package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.applovin.mediation.MaxAdFormat;
import com.applovin.mediation.adapter.MaxAdapter;
import com.applovin.mediation.adapter.MaxAdapterError;
import com.applovin.mediation.adapter.listeners.MaxAdViewAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxInterstitialAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxNativeAdAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxRewardedAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxSignalCollectionListener;
import com.applovin.mediation.adapter.parameters.MaxAdapterResponseParameters;
import com.applovin.sdk.AppLovinSdk;
import com.startapp.sdk.adsbase.StartAppSDK;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * The adapter driven as MAX drives it: a new adapter for each call, on the main thread, with an Activity, parameters
 * of {@link FakeParameters} and listeners of {@link ListenerRecorder}. Each test ends before the adapter initializes
 * the Start.io SDK, so no test sends a request.
 *
 * <p>A load with a configuration that is not valid fails with its error before the call returns, and the adapter does
 * not reach the initialization of the Start.io SDK: the user consent of the parameters, which the adapter copies to the
 * Start.io SDK only after the initialization, stays unwritten. Each test starts with empty app data (orchestrator,
 * {@code clearPackageData}).
 */
@RunWith(AndroidJUnit4.class)
public class AdapterConfigurationTest {
    @Rule
    public final ActivityScenarioRule<TestActivity> activityRule = new ActivityScenarioRule<>(TestActivity.class);

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test
    public void load_noMinCpm_invalidConfiguration() {
        assertEveryLoadFails(validParameters().withoutCustomParameter("minCPM"), MaxAdapterError.INVALID_CONFIGURATION);
    }

    @Test
    public void load_minCpmNotGreaterThanZero_invalidConfiguration() {
        assertEveryLoadFails(validParameters().customParameter("minCPM", 0), MaxAdapterError.INVALID_CONFIGURATION);
    }

    @Test
    public void load_minCpmNotNumber_invalidConfiguration() {
        assertEveryLoadFails(validParameters().customParameter("minCPM", "low"), MaxAdapterError.INVALID_CONFIGURATION);
    }

    @Test
    public void load_noPlacementIdNoAdTag_invalidConfiguration() {
        assertEveryLoadFails(validParameters().result("getThirdPartyAdPlacementId", " "),
                MaxAdapterError.INVALID_CONFIGURATION);
    }

    @Test
    public void load_noMaxAdUnitId_invalidConfiguration() {
        assertEveryLoadFails(validParameters().result("getAdUnitId", ""), MaxAdapterError.INVALID_CONFIGURATION);
    }

    @Test
    public void load_otherAdapterClass_invalidLoadState() {
        assertEveryLoadFails(validParameters().serverParameter("adapter_class", "com.example.OtherAdapter"),
                MaxAdapterError.INVALID_LOAD_STATE);
    }

    @Test
    public void initialize_noAppId_failure() {
        FakeParameters.Builder parameters = validParameters().withoutServerParameter("app_id");
        ListenerRecorder recorder = new ListenerRecorder();

        onMainThread(activity -> newAdapter().initialize(parameters.initialization(), activity,
                recorder.listener(MaxAdapter.OnCompletionListener.class)));

        List<ListenerRecorder.Call> calls = recorder.calls();
        assertEquals(calls.toString(), 1, calls.size());
        assertEquals("onCompletion", calls.get(0).method);
        assertEquals(MaxAdapter.InitializationStatus.INITIALIZED_FAILURE, calls.get(0).args.get(0));
        assertNoPrivacyCopied();
    }

    @Test
    public void collectSignal_failed() {
        ListenerRecorder recorder = new ListenerRecorder();

        onMainThread(activity -> newAdapter().collectSignal(validParameters().signalCollection(MaxAdFormat.BANNER),
                activity, recorder.listener(MaxSignalCollectionListener.class)));

        List<ListenerRecorder.Call> calls = recorder.calls();
        assertEquals(calls.toString(), 1, calls.size());
        assertEquals("onSignalCollectionFailed", calls.get(0).method);
        assertNull(calls.get(0).args.get(0));
    }

    /**
     * @return parameters valid by default, with the user consent and "do not sell" set, so that a copy to the Start.io
     * SDK can be seen
     */
    @NonNull
    private static FakeParameters.Builder validParameters() {
        return new FakeParameters.Builder()
                .result("hasUserConsent", true)
                .result("isDoNotSell", false);
    }

    /**
     * Loads each format with a new adapter, as MAX does, and asserts that each load fails with {@code error} before
     * the call returns, and that the adapter did not initialize the Start.io SDK.
     */
    private void assertEveryLoadFails(@NonNull FakeParameters.Builder builder, @NonNull MaxAdapterError error) {
        MaxAdapterResponseParameters parameters = builder.response();

        assertLoadFails("onInterstitialAdLoadFailed", error, (adapter, activity, recorder) ->
                adapter.loadInterstitialAd(parameters, activity,
                        recorder.listener(MaxInterstitialAdapterListener.class)));
        assertLoadFails("onRewardedAdLoadFailed", error, (adapter, activity, recorder) -> adapter.loadRewardedAd(
                parameters, activity, recorder.listener(MaxRewardedAdapterListener.class)));
        assertLoadFails("onAdViewAdLoadFailed", error, (adapter, activity, recorder) -> adapter.loadAdViewAd(
                parameters, MaxAdFormat.BANNER, activity, recorder.listener(MaxAdViewAdapterListener.class)));
        assertLoadFails("onAdViewAdLoadFailed", error, (adapter, activity, recorder) -> adapter.loadAdViewAd(
                parameters, MaxAdFormat.MREC, activity, recorder.listener(MaxAdViewAdapterListener.class)));
        assertLoadFails("onNativeAdLoadFailed", error, (adapter, activity, recorder) -> adapter.loadNativeAd(
                parameters, activity, recorder.listener(MaxNativeAdAdapterListener.class)));
    }

    private void assertLoadFails(@NonNull String method, @NonNull MaxAdapterError error, @NonNull Load load) {
        ListenerRecorder recorder = new ListenerRecorder();

        onMainThread(activity -> load.run(newAdapter(), activity, recorder));

        recorder.assertOnlyError(method, error.getCode());
        assertNoPrivacyCopied();
    }

    private void assertNoPrivacyCopied() {
        assertFalse(StartAppSDK.getExtras(context).contains("medPas"));
        assertFalse(StartAppSDK.getExtras(context).contains("medCCPA"));
    }

    @NonNull
    private StartIoMediationAdapter newAdapter() {
        return new StartIoMediationAdapter(AppLovinSdk.getInstance(context));
    }

    private void onMainThread(@NonNull ActivityScenario.ActivityAction<TestActivity> action) {
        activityRule.getScenario().onActivity(action);
    }

    /**
     * A load of one format, as MAX calls it.
     */
    private interface Load {
        void run(
                @NonNull StartIoMediationAdapter adapter,
                @NonNull Activity activity,
                @NonNull ListenerRecorder recorder
        );
    }
}
