package com.applovin.mediation.adapters;

import static com.applovin.mediation.adapter.MaxAdapter.InitializationStatus.INITIALIZED_FAILURE;
import static com.applovin.mediation.adapter.MaxAdapter.InitializationStatus.INITIALIZED_SUCCESS;
import static com.applovin.mediation.adapter.MaxAdapterError.INTERNAL_ERROR;
import static com.applovin.mediation.adapter.MaxAdapterError.INVALID_CONFIGURATION;
import static com.applovin.mediation.adapter.MaxAdapterError.INVALID_LOAD_STATE;
import static com.applovin.mediation.adapter.MaxAdapterError.NO_FILL;
import static com.applovin.mediation.adapter.MaxAdapterError.SERVER_ERROR;
import static com.applovin.mediation.adapter.MaxAdapterError.UNSPECIFIED;
import static com.startapp.mediation.applovin.BuildConfig.DEBUG;
import static com.startapp.mediation.applovin.BuildConfig.VERSION_NAME;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.applovin.impl.mediation.MaxRewardImpl;
import com.applovin.mediation.MaxAdFormat;
import com.applovin.mediation.adapter.MaxAdViewAdapter;
import com.applovin.mediation.adapter.MaxAdapterError;
import com.applovin.mediation.adapter.MaxInterstitialAdapter;
import com.applovin.mediation.adapter.MaxNativeAdAdapter;
import com.applovin.mediation.adapter.MaxRewardedAdapter;
import com.applovin.mediation.adapter.MaxSignalProvider;
import com.applovin.mediation.adapter.listeners.MaxAdViewAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxInterstitialAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxNativeAdAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxRewardedAdapterListener;
import com.applovin.mediation.adapter.listeners.MaxSignalCollectionListener;
import com.applovin.mediation.adapter.parameters.MaxAdapterInitializationParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterResponseParameters;
import com.applovin.mediation.adapter.parameters.MaxAdapterSignalCollectionParameters;
import com.applovin.mediation.nativeAds.MaxNativeAd;
import com.applovin.sdk.AppLovinSdk;
import com.applovin.sdk.AppLovinSdkUtils.Size;
import com.startapp.sdk.ads.banner.BannerFormat;
import com.startapp.sdk.ads.banner.BannerListener;
import com.startapp.sdk.ads.banner.BannerRequest;
import com.startapp.sdk.ads.nativead.NativeAdDetails;
import com.startapp.sdk.ads.nativead.NativeAdDisplayListener;
import com.startapp.sdk.ads.nativead.NativeAdInterface;
import com.startapp.sdk.ads.nativead.NativeAdPreferences;
import com.startapp.sdk.ads.nativead.StartAppNativeAd;
import com.startapp.sdk.adsbase.Ad;
import com.startapp.sdk.adsbase.StartAppAd;
import com.startapp.sdk.adsbase.StartAppSDK;
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener;
import com.startapp.sdk.adsbase.adlisteners.AdEventListener;
import com.startapp.sdk.adsbase.model.AdPreferences;
import com.startapp.sdk.core.adm.MediationAdapterInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Keep
public class StartIoMediationAdapter extends MediationAdapterBase implements MaxInterstitialAdapter, MaxRewardedAdapter, MaxAdViewAdapter, MaxNativeAdAdapter, MaxSignalProvider {
    private static final String LOG_TAG = StartIoMediationAdapter.class.getSimpleName();

    /**
     * The local extra parameter that turns an adaptive ad view on; the AppLovin SDK sets it from
     * {@code MaxAdViewConfiguration}.
     */
    private static final String ADAPTIVE_BANNER = "adaptive_banner";

    private static final String TEST_BANNER_AD_UNIT_ID = "test_01_banner_320x50";
    private static final String TEST_MREC_AD_UNIT_ID = "test_02_mrec_300x250";
    private static final String TEST_INTERSTITIAL_PORT_DISPLAY_AD_UNIT_ID = "test_03_interstitial_portrait_display";
    private static final String TEST_INTERSTITIAL_LAND_DISPLAY_AD_UNIT_ID = "test_04_interstitial_landscape_display";
    private static final String TEST_INTERSTITIAL_PORT_VIDEO_AD_UNIT_ID = "test_05_interstitial_portrait_video";
    private static final String TEST_INTERSTITIAL_LAND_VIDEO_AD_UNIT_ID = "test_06_interstitial_landscape_video";
    private static final String TEST_REWARDED_PORT_AD_UNIT_ID = "test_07_rewarded_portrait_video";
    private static final String TEST_REWARDED_LAND_AD_UNIT_ID = "test_08_rewarded_landscape_video";
    private static final String TEST_NATIVE_AD_UNIT_ID = "test_09_native";

    private static final String APP_ID = "app_id";
    private static final String NETWORK_NAME = "network_name";
    private static final String IS_MUTED = "is_muted";

    // NOTE kept for compatibility with the Ad Units set up before adapter 4.0.0; remove in adapter 5.0.0
    private static final String AD_TAG = "adTag";

    private static final String MIN_CPM = "minCPM";
    private static final String NATIVE_ICON_SIZE = "nativeIconSize";
    private static final String NATIVE_MAIN_IMAGE_SIZE = "nativeMainImageSize";

    /**
     * @deprecated the same as {@link #NATIVE_MAIN_IMAGE_SIZE}, which takes precedence, as the primary image of the
     * Start.io SDK is the main image; kept for the publishers that set it
     */
    @Deprecated
    @SuppressWarnings("DeprecatedIsStillUsed")
    private static final String NATIVE_IMAGE_SIZE = "nativeImageSize";

    /**
     * @deprecated the same as {@link #NATIVE_ICON_SIZE}, which takes precedence, as the secondary image of the
     * Start.io SDK is the icon; kept for the publishers that set it
     */
    @Deprecated
    @SuppressWarnings("DeprecatedIsStillUsed")
    private static final String NATIVE_SECONDARY_IMAGE_SIZE = "nativeSecondaryImageSize";

    /**
     * The keys of the icon size, in the order of precedence.
     */
    @VisibleForTesting
    @SuppressWarnings("deprecation")
    static final String[] ICON_SIZE_KEYS = {NATIVE_ICON_SIZE, NATIVE_SECONDARY_IMAGE_SIZE};

    /**
     * The keys of the main image size, in the order of precedence.
     */
    @VisibleForTesting
    @SuppressWarnings("deprecation")
    static final String[] MAIN_IMAGE_SIZE_KEYS = {NATIVE_MAIN_IMAGE_SIZE, NATIVE_IMAGE_SIZE};

    /**
     * An image size: width and height in pixels, with {@code x}, {@code X}, {@code \u00D7} (U+00D7) or whitespace
     * between them, and whitespace around them. Only {@code x} is documented in {@code README.md}.
     */
    @NonNull
    @SuppressWarnings("UnnecessaryUnicodeEscape")
    private static final Pattern IMAGE_SIZE_PATTERN = Pattern.compile("\\s*(\\d{1,5})\\s*[xX\\u00D7\\s]\\s*(\\d{1,5})\\s*");

    /**
     * The mediation name of AppLovin MAX in the Start.io SDK.
     */
    private static final String MEDIATION_NAME = "max";

    /**
     * The start of the error message of the Start.io SDK for an ad that the bid endpoint rejected; the OpenRTB
     * {@code nbr} code follows it.
     */
    @VisibleForTesting
    static final String REJECT_PREFIX = "no bid, nbr ";

    /**
     * The error message of the Start.io SDK for an ad whose source it does not know.
     */
    @VisibleForTesting
    static final String SOURCE_NOT_DEFINED = "source not defined";

    /**
     * The start of the error message of the Start.io SDK for a native ad whose image size has a width or a height of
     * 0 or less.
     */
    @VisibleForTesting
    static final String INVALID_IMAGE_SIZE_PREFIX = "invalid image size: ";

    @Nullable
    private static String initializedAppId;

    @Nullable
    private static String initializedAdUnit;

    /**
     * Whether the Start.io SDK has called the callback of its initialization. Guarded by the class, as
     * {@link #initializedAppId}.
     */
    private static boolean initializationCompleted;

    /**
     * The listeners of {@link #initialize} that wait for the callback of the initialization of the Start.io SDK.
     * Guarded by the class, as {@link #initializedAppId}.
     */
    private static final List<OnCompletionListener> initializationListeners = new ArrayList<>();

    /**
     * The interstitial loaded by this adapter, until it is shown. MAX creates a new adapter for every ad load and shows
     * the ad with the adapter that loaded it, so one ad per adapter is enough.
     */
    @Nullable
    private volatile StartAppAd interstitialAd;

    /**
     * The rewarded ad loaded by this adapter, until it is shown; see {@link #interstitialAd}.
     */
    @Nullable
    private volatile StartAppAd rewardedAd;

    @Keep
    public StartIoMediationAdapter(AppLovinSdk sdk) {
        super(sdk);

        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "constructor");
        }
    }

    @Override
    public void initialize(MaxAdapterInitializationParameters parameters, Activity activity, OnCompletionListener listener) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "initialize");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null) {
            listener.onCompletion(INITIALIZED_FAILURE, null);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "initialize: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onCompletion(INITIALIZED_FAILURE, null);
            return;
        }

        if (!ensureInitialized(activity.getApplicationContext(), parameters, listener)) {
            listener.onCompletion(INITIALIZED_FAILURE, null);
        }
    }

    @Override
    public String getSdkVersion() {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "getSdkVersion");
        }

        return StartAppSDK.getVersion();
    }

    @Override
    public String getAdapterVersion() {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "getAdapterVersion");
        }

        return VERSION_NAME;
    }

    @Override
    public void onDestroy() {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "onDestroy");
        }

        interstitialAd = null;
        rewardedAd = null;
    }

    @Override
    public void loadAdViewAd(
            @Nullable MaxAdapterResponseParameters parameters,
            @Nullable final MaxAdFormat format,
            @Nullable final Activity activity,
            @Nullable final MaxAdViewAdapterListener listener
    ) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: " + (parameters != null ? parameters.getAdUnitId() : null));
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || format == null || activity == null) {
            listener.onAdViewAdLoadFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "loadAdViewAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onAdViewAdLoadFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onAdViewAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        AdPreferences adPreferences = parseAdPreferences(parameters);
        if (adPreferences == null) {
            listener.onAdViewAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onAdViewAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        String testAdUnitId;
        BannerFormat bannerFormat;

        if (format == MaxAdFormat.BANNER) {
            bannerFormat = BannerFormat.BANNER;
            testAdUnitId = TEST_BANNER_AD_UNIT_ID;
        } else if (format == MaxAdFormat.MREC) {
            bannerFormat = BannerFormat.MREC;
            testAdUnitId = TEST_MREC_AD_UNIT_ID;
        } else {
            listener.onAdViewAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (isTestRequest(parameters)) {
            i(testAdUnitIdMessage(parameters, adPreferences.getAdTag(), testAdUnitId));
            adPreferences.setAdTag(testAdUnitId);
        }

        Size size = resolveAdViewSize(parameters, format, activity);

        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: size: " + size.getWidth() + "x" + size.getHeight());
        }

        new BannerRequest(getApplicationContext())
                .setAdFormat(bannerFormat)
                .setAdSize(size.getWidth(), size.getHeight())
                .setAdPreferences(adPreferences)
                .load((creator, error) -> {
                    if (DEBUG) {
                        Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: onFinished: " + error);
                    }

                    if (creator != null) {
                        listener.onAdViewAdLoaded(creator.create(getApplicationContext(), new BannerListener() {
                            @Override
                            public void onReceiveAd(View view) {
                                if (DEBUG) {
                                    Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: onReceiveAd");
                                }
                            }

                            @Override
                            public void onFailedToReceiveAd(View view) {
                                if (DEBUG) {
                                    Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: onFailedToReceiveAd");
                                }
                            }

                            @Override
                            public void onImpression(View view) {
                                if (DEBUG) {
                                    Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: onImpression");
                                }

                                listener.onAdViewAdDisplayed();
                            }

                            @Override
                            public void onClick(View view) {
                                if (DEBUG) {
                                    Log.v(LOG_TAG, debugPrefix() + "loadAdViewAd: onClick");
                                }

                                listener.onAdViewAdClicked();
                            }
                        }));
                    } else {
                        listener.onAdViewAdLoadFailed(resolveError(error));
                    }
                });
    }

    @Override
    public void loadInterstitialAd(
            @Nullable MaxAdapterResponseParameters parameters,
            @Nullable Activity activity,
            @Nullable final MaxInterstitialAdapterListener listener
    ) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadInterstitialAd");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || activity == null) {
            listener.onInterstitialAdLoadFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "loadInterstitialAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onInterstitialAdLoadFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onInterstitialAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        AdPreferences adPreferences = parseAdPreferences(parameters);
        if (adPreferences == null) {
            listener.onInterstitialAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onInterstitialAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (isTestRequest(parameters)) {
            boolean video = new Random().nextBoolean();
            String testAdUnitId;

            if (isPortrait(activity)) {
                testAdUnitId = video ? TEST_INTERSTITIAL_PORT_VIDEO_AD_UNIT_ID : TEST_INTERSTITIAL_PORT_DISPLAY_AD_UNIT_ID;
            } else {
                testAdUnitId = video ? TEST_INTERSTITIAL_LAND_VIDEO_AD_UNIT_ID : TEST_INTERSTITIAL_LAND_DISPLAY_AD_UNIT_ID;
            }

            i(testAdUnitIdMessage(parameters, adPreferences.getAdTag(), testAdUnitId));
            adPreferences.setAdTag(testAdUnitId);
        }

        StartAppAd ad = new StartAppAd(activity.getApplicationContext());
        interstitialAd = ad;

        ad.loadAd(StartAppAd.AdMode.AUTOMATIC, adPreferences, new AdEventListener() {
            @Override
            public void onReceiveAd(@NonNull Ad ad) {
                listener.onInterstitialAdLoaded();
            }

            @Override
            public void onFailedToReceiveAd(@Nullable Ad ad) {
                listener.onInterstitialAdLoadFailed(resolveError(ad));
            }
        });
    }

    @Override
    public void showInterstitialAd(
            @Nullable MaxAdapterResponseParameters parameters,
            @Nullable Activity activity,
            @Nullable final MaxInterstitialAdapterListener listener
    ) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "showInterstitialAd");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || activity == null) {
            listener.onInterstitialAdDisplayFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "showInterstitialAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onInterstitialAdDisplayFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onInterstitialAdDisplayFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onInterstitialAdDisplayFailed(INVALID_CONFIGURATION);
            return;
        }

        StartAppAd ad = interstitialAd;
        interstitialAd = null;

        if (ad == null) {
            listener.onInterstitialAdDisplayFailed(INTERNAL_ERROR);
            return;
        }

        ad.setContext(activity);

        boolean shown = ad.showAd(new AdDisplayListener() {
            @Override
            public void adHidden(Ad ad) {
                listener.onInterstitialAdHidden();
            }

            @Override
            public void adDisplayed(Ad ad) {
                // none
            }

            @Override
            public void adClicked(Ad ad) {
                listener.onInterstitialAdClicked();
            }

            @Override
            public void adNotDisplayed(Ad ad) {
                listener.onInterstitialAdDisplayFailed(resolveError(ad));
            }
        });

        if (shown) {
            listener.onInterstitialAdDisplayed();
        } else {
            listener.onInterstitialAdDisplayFailed(INTERNAL_ERROR);
        }
    }

    @Override
    public void loadRewardedAd(
            @Nullable MaxAdapterResponseParameters parameters,
            @Nullable Activity activity,
            @Nullable final MaxRewardedAdapterListener listener
    ) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadRewardedAd");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || activity == null) {
            listener.onRewardedAdLoadFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "loadRewardedAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onRewardedAdLoadFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onRewardedAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        AdPreferences adPreferences = parseAdPreferences(parameters);
        if (adPreferences == null) {
            listener.onRewardedAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onRewardedAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (isTestRequest(parameters)) {
            String testAdUnitId = isPortrait(activity) ? TEST_REWARDED_PORT_AD_UNIT_ID : TEST_REWARDED_LAND_AD_UNIT_ID;

            i(testAdUnitIdMessage(parameters, adPreferences.getAdTag(), testAdUnitId));
            adPreferences.setAdTag(testAdUnitId);
        }

        adPreferences.setType(Ad.AdType.REWARDED_VIDEO);
        StartAppAd ad = new StartAppAd(activity.getApplicationContext());
        rewardedAd = ad;

        ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, adPreferences, new AdEventListener() {
            @Override
            public void onReceiveAd(@NonNull Ad ad) {
                listener.onRewardedAdLoaded();
            }

            @Override
            public void onFailedToReceiveAd(@Nullable Ad ad) {
                listener.onRewardedAdLoadFailed(resolveError(ad));
            }
        });
    }

    @Override
    public void showRewardedAd(
            @Nullable MaxAdapterResponseParameters parameters,
            @Nullable Activity activity,
            @Nullable final MaxRewardedAdapterListener listener
    ) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "showRewardedAd");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || activity == null) {
            listener.onRewardedAdDisplayFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "showRewardedAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onRewardedAdDisplayFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onRewardedAdDisplayFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onRewardedAdDisplayFailed(INVALID_CONFIGURATION);
            return;
        }

        StartAppAd ad = rewardedAd;
        rewardedAd = null;

        if (ad == null) {
            listener.onRewardedAdDisplayFailed(INTERNAL_ERROR);
            return;
        }

        ad.setVideoListener(() -> {
            if (DEBUG) {
                Log.v(LOG_TAG, debugPrefix() + "showRewardedAd: onVideoCompleted");
            }

            listener.onUserRewarded(MaxRewardImpl.createDefault());
        });

        ad.setContext(activity);

        boolean shown = ad.showAd(new AdDisplayListener() {
            @Override
            public void adHidden(Ad ad) {
                listener.onRewardedAdHidden();
            }

            @Override
            public void adDisplayed(Ad ad) {
                // none
            }

            @Override
            public void adClicked(Ad ad) {
                listener.onRewardedAdClicked();
            }

            @Override
            public void adNotDisplayed(Ad ad) {
                listener.onRewardedAdDisplayFailed(resolveError(ad));
            }
        });

        if (shown) {
            listener.onRewardedAdDisplayed();
        } else {
            listener.onRewardedAdDisplayFailed(INTERNAL_ERROR);
        }
    }

    @Override
    public void loadNativeAd(MaxAdapterResponseParameters parameters, Activity activity, final MaxNativeAdAdapterListener listener) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadNativeAd");
        }

        if (listener == null) {
            return;
        }

        if (parameters == null || activity == null) {
            listener.onNativeAdLoadFailed(UNSPECIFIED);
            return;
        }

        if (isInvalidAdapter(parameters)) {
            if (DEBUG) {
                Log.w(LOG_TAG, debugPrefix() + "loadNativeAd: invalid adapter: " + parameters.getServerParameters());
            }

            listener.onNativeAdLoadFailed(INVALID_LOAD_STATE);
            return;
        }

        String adUnitId = parameters.getAdUnitId();
        if (adUnitId == null || adUnitId.isEmpty()) {
            listener.onNativeAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        NativeAdPreferences adPreferences = parseNativeAdPreferences(parameters);
        if (adPreferences == null) {
            listener.onNativeAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (!ensureInitialized(activity, parameters)) {
            listener.onNativeAdLoadFailed(INVALID_CONFIGURATION);
            return;
        }

        if (isTestRequest(parameters)) {
            i(testAdUnitIdMessage(parameters, adPreferences.getAdTag(), TEST_NATIVE_AD_UNIT_ID));
            adPreferences.setAdTag(TEST_NATIVE_AD_UNIT_ID);
        }

        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "loadNativeAd: icon " + adPreferences.getIconWidth() + "x" + adPreferences.getIconHeight()
                    + ", main image " + adPreferences.getMainImageWidth() + "x" + adPreferences.getMainImageHeight());
        }

        StartAppNativeAd nativeAd = new StartAppNativeAd(getApplicationContext());
        nativeAd.setPreferences(adPreferences);
        nativeAd.loadAd(new AdEventListener() {
            @Override
            public void onReceiveAd(@NonNull Ad ad) {
                if (DEBUG) {
                    Log.v(LOG_TAG, debugPrefix() + "loadNativeAd: onReceiveAd: " + ad);
                }

                ArrayList<NativeAdDetails> nativeAdDetailsList = nativeAd.getNativeAds();
                if (nativeAdDetailsList == null || nativeAdDetailsList.isEmpty()) {
                    listener.onNativeAdLoadFailed(NO_FILL);
                    return;
                }

                NativeAdDetails nativeAdDetails = nativeAdDetailsList.get(0);
                if (nativeAdDetails == null) {
                    listener.onNativeAdLoadFailed(NO_FILL);
                    return;
                }

                if (DEBUG) {
                    Log.v(LOG_TAG, debugPrefix() + "loadNativeAd: onReceiveAd: notify listener");
                }

                listener.onNativeAdLoaded(new MaxStartAppNativeAd(getApplicationContext(), nativeAdDetails, listener), null);
            }

            @Override
            public void onFailedToReceiveAd(@Nullable Ad ad) {
                listener.onNativeAdLoadFailed(resolveError(ad));
            }
        });
    }

    @Override
    public void collectSignal(MaxAdapterSignalCollectionParameters parameters, Activity activity, MaxSignalCollectionListener listener) {
        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "collectSignal");
        }

        listener.onSignalCollectionFailed(null);
    }

    private boolean isInvalidAdapter(@NonNull MaxAdapterParameters parameters) {
        Bundle serverParameters = parameters.getServerParameters();
        if (serverParameters == null) {
            return true;
        }

        String adapterClassName = serverParameters.getString("adapter_class");
        if (adapterClassName == null) {
            return true;
        }

        try {
            if (StartIoMediationAdapter.class.isAssignableFrom(Class.forName(adapterClassName))) {
                // adapter is valid
                return false;
            }
        } catch (Throwable ex) {
            // ignore
        }

        return true;
    }

    private static boolean isValidAdUnitId(@Nullable String adUnitId) {
        return adUnitId != null && !adUnitId.trim().isEmpty();
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean ensureInitialized(@NonNull Context context, @NonNull MaxAdapterParameters parameters) {
        return ensureInitialized(context, parameters, null);
    }

    private boolean ensureInitialized(@NonNull Context context, @NonNull MaxAdapterParameters parameters, @Nullable OnCompletionListener listener) {
        Bundle serverParameters = parameters.getServerParameters();
        if (serverParameters == null) {
            if (DEBUG) {
                Log.e(LOG_TAG, debugPrefix() + "ensureInitialized: no server parameters");
            }

            return false;
        }

        String appId = serverParameters.getString(APP_ID);
        if (appId == null || appId.isEmpty()) {
            if (DEBUG) {
                Log.v(LOG_TAG, debugPrefix() + "ensureInitialized: no app ID");
            }

            return false;
        }

        String networkName = serverParameters.getString(NETWORK_NAME);
        boolean completed;

        synchronized (StartIoMediationAdapter.class) {
            if (initializedAppId == null) {
                StartAppSDK.enableMediationMode(context, MEDIATION_NAME, getAdapterVersion());
                StartAppSDK.initParams(context, appId)
                        .setCallback(StartIoMediationAdapter::onInitializationCompleted)
                        .init();

                initializedAppId = appId;
                initializedAdUnit = parameters.getAdUnitId();

                log(networkName + " initialized with app ID " + appId);
            } else if (!appId.equals(initializedAppId)) {
                log("Ad unit " + parameters.getAdUnitId() + " is configured with app ID " + appId +
                        ", but the adapter has been initialized earlier for ad unit " + initializedAdUnit +
                        " with app ID " + initializedAppId + ". " + networkName +
                        " won't be re-initialized again.");

                return false;
            }

            completed = initializationCompleted;

            // a listener of initialize() completes when the Start.io SDK has initialized, whatever started it: an
            // earlier initialize() or a load
            if (listener != null && !completed) {
                initializationListeners.add(listener);
            }
        }

        if (listener != null && completed) {
            listener.onCompletion(INITIALIZED_SUCCESS, null);
        }

        copyPrivacyParams(context, parameters);
        return true;
    }

    /**
     * The callback of the initialization of the Start.io SDK: completes the listeners of {@link #initialize} that wait
     * for it.
     */
    private static void onInitializationCompleted() {
        List<OnCompletionListener> listeners;

        synchronized (StartIoMediationAdapter.class) {
            initializationCompleted = true;
            listeners = new ArrayList<>(initializationListeners);
            initializationListeners.clear();
        }

        for (OnCompletionListener listener : listeners) {
            listener.onCompletion(INITIALIZED_SUCCESS, null);
        }
    }

    /**
     * Copies the privacy settings of {@code parameters} to the extras of the Start.io SDK: the user consent to
     * {@code medPas}, "do not sell" to {@code medCCPA}. A setting that is not set in MAX ({@code null}) is not written,
     * and a value that the extras already hold is not written again.
     */
    @VisibleForTesting
    static void copyPrivacyParams(@NonNull Context context, @NonNull MaxAdapterParameters parameters) {
        // the parameters carry the settings of MAX at the time of each call, so a change by the publisher reaches the
        // Start.io SDK with the next load
        SharedPreferences extras = StartAppSDK.getExtras(context);
        Map<String, ?> values = extras.getAll();
        SharedPreferences.Editor editor = null;

        editor = putIfChanged(extras, values, editor, "medPas", parameters.hasUserConsent());
        editor = putIfChanged(extras, values, editor, "medCCPA", parameters.isDoNotSell());

        if (editor != null) {
            editor.apply();
        }
    }

    /**
     * @return {@code editor}, created from {@code preferences} if it is {@code null}, with {@code value} put when it
     * is not {@code null} and differs from the value of {@code key} in {@code values}; otherwise {@code editor} as it is
     */
    @Nullable
    @SuppressLint("CommitPrefEdits") // applied by copyPrivacyParams
    private static SharedPreferences.Editor putIfChanged(
            @NonNull SharedPreferences preferences,
            @NonNull Map<String, ?> values,
            @Nullable SharedPreferences.Editor editor,
            @NonNull String key,
            @Nullable Boolean value
    ) {
        if (value == null || value.equals(values.get(key))) {
            return editor;
        }

        SharedPreferences.Editor result = editor != null ? editor : preferences.edit();
        result.putBoolean(key, value);
        return result;
    }

    /**
     * @return the preferences of a native ad request, or {@code null} after a warning when the custom parameters are not
     * valid (see {@link #fillAdPreferences})
     */
    @Nullable
    private NativeAdPreferences parseNativeAdPreferences(@NonNull MaxAdapterResponseParameters parameters) {
        CustomValues customParameters = customValues(parameters);
        NativeAdPreferences result = new NativeAdPreferences();

        if (!fillAdPreferences(parameters, customParameters, result)) {
            return null;
        }

        result.setAutoBitmapDownload(true);

        int[] iconSize = imageSize(customParameters, ICON_SIZE_KEYS);
        if (iconSize != null) {
            result.setIconSize(iconSize[0], iconSize[1]);
        }

        int[] mainImageSize = imageSize(customParameters, MAIN_IMAGE_SIZE_KEYS);
        if (mainImageSize != null) {
            result.setMainImageSize(mainImageSize[0], mainImageSize[1]);
        }

        return result;
    }

    /**
     * @return the image size of the first of {@code keys} that is set, or {@code null} when none is set or the value
     * of that key is not a valid image size; the SDK then uses its default size
     */
    @Nullable
    private int[] imageSize(@NonNull CustomValues parameters, @NonNull String... keys) {
        for (String key : keys) {
            String value = parameters.getString(key);
            if (value == null) {
                continue;
            }

            int[] result = parseImageSize(value);
            if (result == null) {
                log("The custom parameter " + key + " is not a valid image size, such as \"150x150\": \"" + value + "\"; the default size is used");
            }
            return result;
        }

        return null;
    }

    /**
     * @return the width and the height of {@link #IMAGE_SIZE_PATTERN}, or {@code null} when {@code value} does not
     * match it or the width or the height is 0
     */
    @VisibleForTesting
    @Nullable
    static int[] parseImageSize(@NonNull String value) {
        Matcher matcher = IMAGE_SIZE_PATTERN.matcher(value);
        if (!matcher.matches()) {
            return null;
        }

        String widthString = matcher.group(1);
        String heightString = matcher.group(2);
        if (widthString == null || heightString == null) {
            return null;
        }

        int width = Integer.parseInt(widthString);
        int height = Integer.parseInt(heightString);
        return width > 0 && height > 0 ? new int[]{width, height} : null;
    }

    /**
     * @return the preferences of an ad request, or {@code null} after a warning when the custom parameters are not
     * valid (see {@link #fillAdPreferences})
     */
    @Nullable
    private AdPreferences parseAdPreferences(@NonNull MaxAdapterResponseParameters parameters) {
        AdPreferences result = new AdPreferences();
        return fillAdPreferences(parameters, customValues(parameters), result) ? result : null;
    }

    /**
     * Fills {@code result} from the parameters of the ad request.
     *
     * @return {@code false} after a warning, with {@code result} not filled, when the custom parameter {@code minCPM}
     * is not a number greater than 0 or the ad request has no Ad Unit ID; the load then fails with
     * {@link MaxAdapterError#INVALID_CONFIGURATION} and sends no request
     */
    private boolean fillAdPreferences(
            @NonNull MaxAdapterResponseParameters parameters,
            @NonNull CustomValues customParameters,
            @NonNull AdPreferences result
    ) {
        Double minCpm = getMinCpm(customParameters);
        if (minCpm == null) {
            List<Object> values = customParameters.get(MIN_CPM);

            w("Ad unit " + parameters.getAdUnitId() + ": the custom parameter " + MIN_CPM
                    + (values.isEmpty() ? " is missing" : " is not a number greater than 0: " + values)
                    + "; the ad is not loaded");

            return false;
        }

        // the custom parameter adTag is read only for compatibility with old Ad Units: see AD_TAG
        String placementId = parameters.getThirdPartyAdPlacementId();
        String adUnitId = chooseAdUnitId(customParameters.getText(AD_TAG), placementId);
        if (adUnitId == null) {
            w("Ad unit " + parameters.getAdUnitId() + ": the placement ID is empty; the ad is not loaded");
            return false;
        }

        if (!isValidAdUnitId(placementId)) {
            w("Ad unit " + parameters.getAdUnitId() + ": the placement ID is empty, so the Start.io Ad Unit ID is taken"
                    + " from the custom parameter " + AD_TAG + ", which the next major version of the adapter"
                    + " will not read; put the Start.io Ad Unit ID into the placement ID");
        }

        Bundle serverParameters = parameters.getServerParameters();
        if (serverParameters != null) {
            if (serverParameters.getBoolean(IS_MUTED)) {
                result.muteVideo();
            }
        }

        result.setAdTag(adUnitId);
        result.setMinCpm(minCpm);
        result.setMediationAdapterInfo(new MediationAdapterInfo(MEDIATION_NAME, VERSION_NAME, AppLovinSdk.VERSION));

        String maxAdUnitId = parameters.getAdUnitId();
        if (maxAdUnitId != null && !maxAdUnitId.isEmpty()) {
            result.setPlacementId(maxAdUnitId);
        }

        return true;
    }

    /**
     * @return whether the ad request asks for test ads: MAX test mode or test ads of the Start.io SDK
     */
    private static boolean isTestRequest(@NonNull MaxAdapterResponseParameters parameters) {
        // the two test switches that the adapter honors: README.md, section Testing
        return parameters.isTesting() || StartAppSDK.isTestAdsEnabled();
    }

    /**
     * @return the log message of a test request: which test flag is set, and that the production Ad Unit ID is replaced
     * with {@code testAdUnitId}. The adapter honors the test flag of AppLovin MAX as well as the test flag of the Start.io
     * SDK: a test request gets a Start.io test ad, whatever the fill of real ads.
     */
    @NonNull
    private static String testAdUnitIdMessage(
            @NonNull MaxAdapterResponseParameters parameters,
            @Nullable String adUnitId,
            @NonNull String testAdUnitId
    ) {
        List<String> flags = new ArrayList<>();
        if (parameters.isTesting()) {
            flags.add("the test flag of AppLovin MAX (isTesting())");
        }
        if (StartAppSDK.isTestAdsEnabled()) {
            flags.add("the test flag of Start.io (StartAppSDK.setTestAdsEnabled(true))");
        }

        return "Test request by " + TextUtils.join(" and ", flags) + ": the production Ad Unit ID " + adUnitId
                + " is replaced with the Start.io test Ad Unit ID " + testAdUnitId;
    }

    /**
     * @return whether the screen of {@code context} is in portrait orientation; any other orientation counts as
     * landscape
     */
    private static boolean isPortrait(@NonNull Context context) {
        return context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT;
    }

    @NonNull
    // Bundle.get keeps the type of each value; see CustomValues
    @SuppressWarnings("deprecation")
    private static CustomValues customValues(@NonNull MaxAdapterResponseParameters parameters) {
        Map<String, Object> result = new HashMap<>();

        Bundle customParameters = parameters.getCustomParameters();
        if (customParameters != null) {
            for (String key : customParameters.keySet()) {
                result.put(key, customParameters.get(key));
            }
        }

        return new CustomValues(result);
    }

    /**
     * The custom parameters of an ad unit, read by key with the case ignored: the publisher types the keys by hand.
     * When several keys differ only in case, their values are read in lexicographic order of the keys
     * ({@link String#compareTo}). The case rule is not documented in {@code README.md}.
     */
    @VisibleForTesting
    static final class CustomValues {
        @NonNull
        private final TreeMap<String, Object> values;

        CustomValues(@NonNull Map<String, ?> values) {
            this.values = new TreeMap<>(values);
        }

        /**
         * @return the values of the keys equal to {@code key} in lower case
         */
        @NonNull
        List<Object> get(@NonNull String key) {
            String lowerCaseKey = key.toLowerCase(Locale.ROOT);
            List<Object> result = new ArrayList<>();
            for (Map.Entry<String, Object> entry : values.entrySet()) {
                if (entry.getKey().toLowerCase(Locale.ROOT).equals(lowerCaseKey)) {
                    result.add(entry.getValue());
                }
            }
            return result;
        }

        /**
         * @return the first value of {@link #get} that is a string, or {@code null}
         */
        @Nullable
        String getString(@NonNull String key) {
            for (Object value : get(key)) {
                if (value instanceof String) {
                    return (String) value;
                }
            }
            return null;
        }

        /**
         * @return the first value of {@link #get} that is not {@code null}: a string as is, a value of another type as
         * its {@code toString()}, so that a JSON number entered without quotes keeps its text; or {@code null}
         */
        @Nullable
        String getText(@NonNull String key) {
            for (Object value : get(key)) {
                if (value != null) {
                    return value.toString();
                }
            }
            return null;
        }
    }

    /**
     * @return the first value of {@link #MIN_CPM} that {@link #parseMinCpm(Object)} accepts, or {@code null}
     */
    @VisibleForTesting
    @Nullable
    static Double getMinCpm(@NonNull CustomValues customValues) {
        for (Object value : customValues.get(MIN_CPM)) {
            Double result = parseMinCpm(value);
            if (result != null) {
                return result;
            }
        }

        return null;
    }

    /**
     * @param value the custom parameter {@code minCPM}: a number, or a string with a number
     * @return the min CPM, or {@code null} when {@code value} is not a finite number greater than 0, which the server
     * requires of {@code imp.bidfloor}
     */
    @VisibleForTesting
    @Nullable
    static Double parseMinCpm(@Nullable Object value) {
        double result;

        if (value instanceof Number) {
            result = ((Number) value).doubleValue();
        } else if (value instanceof String) {
            try {
                result = Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException ex) {
                if (DEBUG) {
                    Log.w(LOG_TAG, "parseMinCpm: " + value, ex);
                }

                return null;
            }
        } else {
            return null;
        }

        return result > 0 && !Double.isInfinite(result) ? result : null;
    }

    /**
     * @return the size in dp of the banner or MREC that the publisher asked for with {@code MaxAdViewConfiguration}
     * (AppLovin SDK 13.2+), or the standard size of {@code format} when the ad view is not adaptive
     */
    @VisibleForTesting
    @NonNull
    Size resolveAdViewSize(
            @NonNull MaxAdapterParameters parameters,
            @NonNull MaxAdFormat format,
            @NonNull Context context
    ) {
        // the AppLovin SDK passes MaxAdViewConfiguration as local extra parameters, which the helpers of
        // MediationAdapterBase read; isAdaptiveAdViewFormat() accepts an MREC only when it is inline
        if (!isAdaptiveBanner(parameters.getLocalExtraParameters()) || !isAdaptiveAdViewFormat(format, parameters)) {
            return format.getSize();
        }

        int widthDp = getAdaptiveAdViewWidth(parameters, context);
        boolean inline = isInlineAdaptiveAdView(parameters);
        int inlineMaxHeightDp = inline ? getInlineAdaptiveAdViewMaximumHeight(parameters) : 0;

        if (DEBUG) {
            Log.v(LOG_TAG, debugPrefix() + "resolveAdViewSize: " + (inline ? "inline" : "anchored") + ", width: "
                    + widthDp + ", inline maximum height: " + inlineMaxHeightDp);
        }

        return chooseAdaptiveSize(widthDp, format.getAdaptiveSize(widthDp, context), inline, inlineMaxHeightDp);
    }

    /**
     * @return whether the local extra parameter {@code adaptive_banner} is {@code true}, as a string or a boolean, in
     * any case
     */
    @VisibleForTesting
    static boolean isAdaptiveBanner(@Nullable Map<String, Object> localExtras) {
        return localExtras != null && Boolean.parseBoolean(String.valueOf(localExtras.get(ADAPTIVE_BANNER)));
    }

    /**
     * @return {@code anchoredSize} for an anchored ad view; for an inline ad view, {@code widthDp} and
     * {@code inlineMaxHeightDp}, or the height of {@code anchoredSize} when {@code inlineMaxHeightDp} is 0 or less
     */
    @VisibleForTesting
    @NonNull
    static Size chooseAdaptiveSize(int widthDp, @NonNull Size anchoredSize, boolean inline, int inlineMaxHeightDp) {
        if (!inline) {
            return anchoredSize;
        }

        return new Size(widthDp, inlineMaxHeightDp > 0 ? inlineMaxHeightDp : anchoredSize.getHeight());
    }

    /**
     * @return {@code placementId} when it is not empty or whitespace, otherwise {@code legacyAdTag} when it is not,
     * otherwise {@code null}
     */
    @VisibleForTesting
    @Nullable
    static String chooseAdUnitId(@Nullable String legacyAdTag, @Nullable String placementId) {
        if (isValidAdUnitId(placementId)) {
            return placementId;
        }

        if (isValidAdUnitId(legacyAdTag)) {
            return legacyAdTag;
        }

        return null;
    }

    @NonNull
    private static MaxAdapterError resolveError(@Nullable Ad ad) {
        return resolveError(ad != null ? ad.getErrorMessage() : null);
    }

    @VisibleForTesting
    @NonNull
    static MaxAdapterError resolveError(@Nullable String message) {
        if (message == null) {
            return UNSPECIFIED;
        }

        if (message.startsWith(REJECT_PREFIX)) {
            try {
                return new MaxAdapterError(NO_FILL, Integer.parseInt(message.substring(REJECT_PREFIX.length())), message);
            } catch (NumberFormatException ex) {
                if (DEBUG) {
                    Log.w(LOG_TAG, "resolveError: " + message, ex);
                }

                return new MaxAdapterError(NO_FILL, 0, message);
            }
        }

        if (message.startsWith(INVALID_IMAGE_SIZE_PREFIX)) {
            return new MaxAdapterError(NO_FILL, 0, message);
        }

        if (message.equals(SOURCE_NOT_DEFINED)) {
            // an error on our side (metadata or SDK), not a mistake of the publisher, so not INVALID_CONFIGURATION
            return new MaxAdapterError(INTERNAL_ERROR, 0, message);
        }

        if (message.contains("204") || message.contains("Empty Response")) {
            return NO_FILL;
        }

        if (message.contains(", status 5")) {
            return SERVER_ERROR;
        }

        return UNSPECIFIED;
    }

    static class MaxStartAppNativeAd extends MaxNativeAd {
        @NonNull
        final NativeAdDetails nativeAdDetails;

        @NonNull
        final MaxNativeAdAdapterListener listener;

        @NonNull
        static Builder createBuilder(@NonNull Context context, @NonNull NativeAdDetails nativeAdDetails) {
            Builder builder = new Builder()
                    .setAdFormat(MaxAdFormat.NATIVE)
                    .setTitle(nativeAdDetails.getTitle())
                    .setBody(nativeAdDetails.getDescription())
                    .setCallToAction(nativeAdDetails.getCallToAction());

            // the secondary image of the Start.io SDK is the icon
            Bitmap iconBitmap = nativeAdDetails.getSecondaryImageBitmap();
            if (iconBitmap != null) {
                builder.setIcon(new MaxNativeAdImage(new BitmapDrawable(context.getResources(), iconBitmap)));
            }

            Bitmap mainImageBitmap = nativeAdDetails.getImageBitmap();
            if (mainImageBitmap != null) {
                ImageView imageView = new ImageView(context);
                imageView.setImageDrawable(new BitmapDrawable(context.getResources(), mainImageBitmap));
                imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
                builder.setMediaView(imageView);
            }

            return builder;
        }

        MaxStartAppNativeAd(@NonNull Context context, @NonNull NativeAdDetails nativeAdDetails, @NonNull MaxNativeAdAdapterListener listener) {
            super(createBuilder(context, nativeAdDetails));

            this.nativeAdDetails = nativeAdDetails;
            this.listener = listener;
        }

        /**
         * Registers {@code container} for the impression and makes clickable the views of {@code clickableViews}
         * and the main image ({@link #getMediaView()}), without changing {@code clickableViews}. When there is no
         * such view, the whole {@code container} is clickable.
         *
         * @return always {@code true}: the views are registered, so MAX does not call the deprecated
         * {@code prepareViewForInteraction(MaxNativeAdView)}, which this class does not override
         */
        @Override
        public boolean prepareForInteraction(@NonNull List<View> clickableViews, @NonNull ViewGroup container) {
            List<View> views = new ArrayList<>(clickableViews);

            View mediaView = getMediaView();
            if (mediaView != null && !views.contains(mediaView)) {
                views.add(mediaView);
            }

            registerViewForInteraction(container, views);
            return true;
        }

        private void registerViewForInteraction(@NonNull View view, @NonNull List<View> clickableViews) {
            nativeAdDetails.registerViewForInteraction(view, clickableViews, new NativeAdDisplayListener() {
                @Override
                public void adDisplayed(NativeAdInterface nativeAdInterface) {
                    listener.onNativeAdDisplayed(null);
                }

                @Override
                public void adClicked(NativeAdInterface nativeAdInterface) {
                    listener.onNativeAdClicked();
                }

                @Override
                public void adHidden(NativeAdInterface nativeAdInterface) {
                    // none
                }

                @Override
                public void adNotDisplayed(NativeAdInterface nativeAdInterface) {
                    // none
                }
            });
        }
    }

    @NonNull
    private String debugPrefix() {
        if (DEBUG) {
            return "[" + Integer.toHexString(hashCode()) + "]: ";
        }

        return "";
    }
}
