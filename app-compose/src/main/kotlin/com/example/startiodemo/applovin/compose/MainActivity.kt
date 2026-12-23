package com.example.startiodemo.applovin.compose

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.applovin.mediation.MaxAd
import com.applovin.mediation.MaxAdFormat
import com.applovin.mediation.MaxAdListener
import com.applovin.mediation.MaxAdViewAdListener
import com.applovin.mediation.MaxError
import com.applovin.mediation.MaxNetworkResponseInfo
import com.applovin.mediation.MaxReward
import com.applovin.mediation.MaxRewardedAdListener
import com.applovin.mediation.adapters.StartAppMediationAdapter
import com.applovin.mediation.adapters.StartIoMediationAdapter
import com.applovin.mediation.ads.MaxAdView
import com.applovin.mediation.ads.MaxInterstitialAd
import com.applovin.mediation.ads.MaxRewardedAd
import com.applovin.mediation.nativeAds.MaxNativeAdListener
import com.applovin.mediation.nativeAds.MaxNativeAdLoader
import com.applovin.mediation.nativeAds.MaxNativeAdView
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder
import com.applovin.sdk.AppLovinMediationProvider
import com.applovin.sdk.AppLovinSdk
import com.applovin.sdk.AppLovinSdkInitializationConfiguration
import com.google.android.gms.ads.identifier.AdvertisingIdClient
import com.startapp.sdk.adsbase.StartAppSDK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private companion object {
        val LOG_TAG: String = MainActivity::class.java.simpleName

        // MAX test mode: true bypasses your MAX waterfall; see README.md, section Testing
        const val TEST_ADS = true

        // TODO put your AppLovin SDK key here
        const val SDK_KEY = "i5rv5A3kmLsSHaPHEVzuMoNBquz1mbUhin3U0Ot8JWqE1ii8AcSeMSUn9FuLeGSPAxxWvAW36My_MND1TWAKST"

        // TODO put your production Ad Units here to test the integration
        const val INTERSTITIAL_AD_UNIT_ID = "1a303ba90ea92c42"
        const val REWARDED_AD_UNIT_ID = "2610e10e6c9422a8"
        const val BANNER_AD_UNIT_ID = "07ce6384f0204cb7"
        const val MREC_AD_UNIT_ID = "adc310d2c957a3b2"
        const val NATIVE_AD_UNIT_ID = "f99ffbedde6bf994"

        /**
         * Mediation adapter class names of Start.io, as set in the MAX custom network.
         */
        val ADAPTER_CLASSES: List<String> = listOf(
            StartIoMediationAdapter::class.java.name,
            StartAppMediationAdapter::class.java.name,
        )

        val spaceNormal = 8.dp
        val spaceHalf = 4.dp

        val initializedFlow = MutableStateFlow<Boolean?>(null)
    }

    internal enum class AdState {
        IDLE,
        LOADING,
        VISIBLE,
    }

    private val interstitialAdFlow = MutableStateFlow<Pair<MaxInterstitialAd?, AdState>?>(null)
    private val rewardedAdFlow = MutableStateFlow<Pair<MaxRewardedAd?, AdState>?>(null)
    private val bannerAdFlow = MutableStateFlow<Pair<MaxAdView?, AdState>?>(null)
    private val mrecAdFlow = MutableStateFlow<Pair<MaxAdView?, AdState>?>(null)
    private val nativeAdFlow = MutableStateFlow<Pair<MaxNativeAdView?, AdState>?>(null)

    private val adUnits = AdUnits(
        interstitialAdUnitId = INTERSTITIAL_AD_UNIT_ID,
        rewardedAdUnitId = REWARDED_AD_UNIT_ID,
        bannerAdUnitId = BANNER_AD_UNIT_ID,
        mrecAdUnitId = MREC_AD_UNIT_ID,
        nativeAdUnitId = NATIVE_AD_UNIT_ID,
    )

    private var nativeAdLoader: MaxNativeAdLoader? = null
    private var nativeAd: MaxAd? = null

    @SuppressLint("AdvertisingIdPolicy")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (initializedFlow.value == null) {
            initializedFlow.value = false

            // Start.io test ads: keep for every test, remove in production; see README.md, section Testing
            StartAppSDK.setTestAdsEnabled(true)

            // AppLovin verbose logging: without it the AppLovin SDK drops the log lines of the adapter (see AGENTS.md); remove it in production
            AppLovinSdk.getInstance(applicationContext).settings.setVerboseLogging(true)

            lifecycleScope.launch(Dispatchers.Default) {
                var advertisingId: String? = null

                try {
                    advertisingId = AdvertisingIdClient.getAdvertisingIdInfo(applicationContext).id
                } catch (ex: Throwable) {
                    Log.w(LOG_TAG, ex)
                }

                val list = if (isTestAds() && advertisingId != null) listOf(advertisingId) else emptyList()

                val initConfig = AppLovinSdkInitializationConfiguration.builder(SDK_KEY)
                    .setMediationProvider(AppLovinMediationProvider.MAX)
                    .setTestDeviceAdvertisingIds(list)
                    .build()

                AppLovinSdk.getInstance(applicationContext).initialize(initConfig) {
                    initializedFlow.value = true
                }
            }
        }

        // region Compose layout

        setContent {
            val helper = helper()

            Scaffold(
                topBar = {
                    Surface(shadowElevation = spaceHalf) {
                        TopAppBar(
                            title = {
                                SingleLineText("AppLovin ${AppLovinSdk.VERSION} - Start.io ${StartAppSDK.getVersion()}")
                            }
                        )
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(innerPadding),
                    verticalArrangement = Arrangement.spacedBy(spaceHalf),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(spaceHalf))

                    LoadShowRow(
                        helper = helper,
                        state = helper.interstitialAd,
                        onLoad = ::loadInterstitial,
                        onShow = ::showInterstitial,
                        text = "Interstitial",
                    )

                    LoadShowRow(
                        helper = helper,
                        state = helper.rewardedAd,
                        onLoad = ::loadRewarded,
                        onShow = ::showRewarded,
                        text = "Rewarded",
                    )

                    LoadShowHideRow(
                        helper = helper,
                        state = helper.bannerAd,
                        onLoad = ::loadBanner,
                        onShow = { showAdView(bannerAdFlow) },
                        onHide = { hideAdView(bannerAdFlow) },
                        text = "Banner",
                    )

                    LoadShowHideRow(
                        helper = helper,
                        state = helper.mrecAd,
                        onLoad = ::loadMrec,
                        onShow = { showAdView(mrecAdFlow) },
                        onHide = { hideAdView(mrecAdFlow) },
                        text = "Mrec",
                    )

                    LoadShowHideRow(
                        helper = helper,
                        state = helper.nativeAd,
                        onLoad = ::loadNative,
                        onShow = ::showNative,
                        onHide = ::hideNative,
                        text = "Native",
                    )

                    Button(
                        modifier = Modifier
                            .padding(horizontal = spaceNormal)
                            .fillMaxWidth(),
                        onClick = { AppLovinSdk.getInstance(applicationContext).showMediationDebugger() },
                        enabled = helper.initialized.value == true,
                    ) {
                        ButtonText("Open\nMediation Debugger")
                    }

                    if (helper.isHideButtonEnabled(helper.bannerAd)) {
                        helper.bannerAd.value?.first?.let {
                            AdView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(dimensionResource(R.dimen.banner_height)),
                                view = it,
                            )
                        }
                    }

                    if (helper.isHideButtonEnabled(helper.mrecAd)) {
                        helper.mrecAd.value?.first?.let {
                            AdView(
                                modifier = Modifier.size(
                                    dimensionResource(R.dimen.mrec_width),
                                    dimensionResource(R.dimen.mrec_height),
                                ),
                                view = it,
                            )
                        }
                    }

                    if (helper.isHideButtonEnabled(helper.nativeAd)) {
                        helper.nativeAd.value?.first?.let {
                            AdView(modifier = Modifier.fillMaxWidth(), view = it)
                        }
                    }
                }
            }
        }

        // endregion
    }

    override fun onDestroy() {
        // Release the ads of this screen, they are not reused after it is destroyed.
        // An ad that is still loading is released by its load callback, see isDestroyed.
        bannerAdFlow.value?.first?.let { destroyAdView(it) }
        mrecAdFlow.value?.first?.let { destroyAdView(it) }
        destroyNativeAd()
        interstitialAdFlow.value?.first?.destroy()

        // MaxRewardedAd is a shared instance per ad unit, so it is not destroyed here

        super.onDestroy()
    }

    // region Helper

    @Composable
    private fun helper(): Helper = Helper(
        initialized = initializedFlow.collectAsState(),
        interstitialAd = interstitialAdFlow.collectAsState(),
        rewardedAd = rewardedAdFlow.collectAsState(),
        bannerAd = bannerAdFlow.collectAsState(),
        mrecAd = mrecAdFlow.collectAsState(),
        nativeAd = nativeAdFlow.collectAsState(),
    )

    internal class Helper(
        val initialized: State<Boolean?>,
        val interstitialAd: State<Pair<MaxInterstitialAd?, AdState>?>,
        val rewardedAd: State<Pair<MaxRewardedAd?, AdState>?>,
        val bannerAd: State<Pair<MaxAdView?, AdState>?>,
        val mrecAd: State<Pair<MaxAdView?, AdState>?>,
        val nativeAd: State<Pair<MaxNativeAdView?, AdState>?>,
    ) {
        private fun isInitialized(): Boolean = initialized.value == true

        fun isLoadButtonEnabled(state: State<Pair<Any?, AdState>?>): Boolean {
            val pair = state.value
            return (pair == null || pair.first == null && pair.second != AdState.LOADING) && isInitialized()
        }

        fun isShowButtonEnabled(state: State<Pair<Any?, AdState>?>): Boolean {
            val pair = state.value
            return pair?.first != null && pair.second != AdState.VISIBLE
        }

        fun isHideButtonEnabled(state: State<Pair<Any?, AdState>?>): Boolean {
            val pair = state.value
            return pair != null && pair.second == AdState.VISIBLE
        }
    }

    // endregion

    // region Banner & Mrec

    private fun loadBanner() {
        loadAdView(MaxAdFormat.BANNER, adUnits.bannerAdUnitId, bannerAdFlow)
    }

    private fun loadMrec() {
        loadAdView(MaxAdFormat.MREC, adUnits.mrecAdUnitId, mrecAdFlow)
    }

    private fun loadAdView(format: MaxAdFormat, adUnitId: String, flow: MutableStateFlow<Pair<MaxAdView?, AdState>?>) {
        flow.value = Pair(null, AdState.LOADING)

        val adView = MaxAdView(adUnitId, format)
        adView.setListener(object : MaxAdViewAdListener {
            override fun onAdLoaded(ad: MaxAd) {
                Log.v(LOG_TAG, "loadAdView: onAdLoaded: $ad")

                if (isDestroyed) {
                    destroyAdView(adView)
                    return
                }

                if (isAllowedAd(ad)) {
                    // An auto-refresh of a loaded or visible ad keeps its state
                    if (flow.value?.second == AdState.LOADING) {
                        flow.value = Pair(adView, AdState.IDLE)
                    }
                } else {
                    flow.value = null
                    destroyAdView(adView)
                }
            }

            override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
                Log.w(LOG_TAG, "loadAdView: onAdLoadFailed: $error")

                if (isDestroyed) {
                    destroyAdView(adView)
                    return
                }

                // A failed auto-refresh of a visible ad keeps the current ad on screen
                if (flow.value?.second == AdState.LOADING) {
                    flow.value = null
                    destroyAdView(adView)
                }
            }

            override fun onAdExpanded(ad: MaxAd) {
                Log.v(LOG_TAG, "onAdExpanded: $ad")
            }

            override fun onAdCollapsed(ad: MaxAd) {
                Log.v(LOG_TAG, "onAdCollapsed: $ad")
            }

            override fun onAdDisplayed(ad: MaxAd) {
                Log.v(LOG_TAG, "onAdDisplayed: $ad")
            }

            override fun onAdHidden(ad: MaxAd) {
                Log.v(LOG_TAG, "onAdHidden: $ad")
            }

            override fun onAdClicked(ad: MaxAd) {
                Log.v(LOG_TAG, "onAdClicked: $ad")
            }

            override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
                Log.v(LOG_TAG, "onAdDisplayFailed: $ad, error: $error")
            }
        })

        adView.loadAd()
    }

    private fun showAdView(flow: MutableStateFlow<Pair<MaxAdView?, AdState>?>) {
        val adView = flow.value?.first
        if (adView != null) {
            flow.value = Pair(adView, AdState.VISIBLE)
        } else {
            Toast.makeText(this, "AdView is not ready", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideAdView(flow: MutableStateFlow<Pair<MaxAdView?, AdState>?>) {
        flow.value?.first?.let { destroyAdView(it) }
        flow.value = Pair(null, AdState.IDLE)
    }

    /**
     * Stops auto-refresh and releases the ad view, removing it from the screen if it is shown.
     */
    private fun destroyAdView(adView: MaxAdView) {
        adView.setListener(null)
        (adView.parent as? ViewGroup)?.removeView(adView)
        adView.destroy()
    }

    // endregion

    // region Native

    private fun loadNative() {
        nativeAdFlow.value = Pair(null, AdState.LOADING)

        destroyNativeAd()

        val loader = MaxNativeAdLoader(adUnits.nativeAdUnitId)
        nativeAdLoader = loader
        loader.setNativeAdListener(object : MaxNativeAdListener() {
            override fun onNativeAdLoaded(adView: MaxNativeAdView?, ad: MaxAd) {
                Log.v(LOG_TAG, "loadNative: onNativeAdLoaded: $adView, $ad")

                if (isDestroyed) {
                    loader.destroy(ad)
                    loader.destroy()
                    return
                }

                nativeAd = ad

                if (adView != null && isAllowedAd(ad)) {
                    nativeAdFlow.value = Pair(adView, AdState.IDLE)
                } else {
                    nativeAdFlow.value = null
                    destroyNativeAd()
                }
            }

            override fun onNativeAdLoadFailed(adUnitId: String, error: MaxError) {
                Log.w(LOG_TAG, "loadNative: onNativeAdLoadFailed: $error")

                nativeAdFlow.value = null
                destroyNativeAd()
            }

            override fun onNativeAdClicked(ad: MaxAd) {
                Log.v(LOG_TAG, "onNativeAdClicked: $ad")
            }
        })

        loader.loadAd(createNativeAdView())
    }

    /**
     * @return the view of `R.layout.native_ad_view`, which shows the icon and the main image of the ad
     */
    private fun createNativeAdView(): MaxNativeAdView {
        val binder = MaxNativeAdViewBinder.Builder(R.layout.native_ad_view)
            .setIconImageViewId(R.id.native_icon)
            .setTitleTextViewId(R.id.native_title)
            .setAdvertiserTextViewId(R.id.native_advertiser)
            .setStarRatingContentViewGroupId(R.id.native_star_rating)
            .setOptionsContentViewGroupId(R.id.native_options)
            .setBodyTextViewId(R.id.native_body)
            .setMediaContentViewGroupId(R.id.native_media)
            .setCallToActionButtonId(R.id.native_call_to_action)
            .build()
        return MaxNativeAdView(binder, this)
    }

    private fun showNative() {
        val adView = nativeAdFlow.value?.first
        if (adView != null) {
            nativeAdFlow.value = Pair(adView, AdState.VISIBLE)
        } else {
            Toast.makeText(this, "Native is not ready", Toast.LENGTH_SHORT).show()
            nativeAdFlow.value = null
        }
    }

    private fun hideNative() {
        nativeAdFlow.value = null

        destroyNativeAd()
    }

    /**
     * Releases the loaded native ad and its loader.
     */
    private fun destroyNativeAd() {
        nativeAdLoader?.let { loader ->
            nativeAd?.let { loader.destroy(it) }
            loader.destroy()
        }

        nativeAdLoader = null
        nativeAd = null
    }

    // endregion

    // region Interstitial

    private fun loadInterstitial() {
        interstitialAdFlow.value = Pair(null, AdState.LOADING)

        val interstitialAd = MaxInterstitialAd(adUnits.interstitialAdUnitId)
        interstitialAd.setListener(object : MaxAdListener {
            override fun onAdLoaded(ad: MaxAd) {
                Log.v(LOG_TAG, "loadInterstitial: onAdLoaded: $ad")

                if (isDestroyed) {
                    interstitialAd.destroy()
                    return
                }

                if (isAllowedAd(ad)) {
                    interstitialAdFlow.value = Pair(interstitialAd, AdState.IDLE)
                } else {
                    interstitialAdFlow.value = null
                    interstitialAd.destroy()
                }
            }

            override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
                Log.w(LOG_TAG, "loadInterstitial: onAdLoadFailed: $error")

                interstitialAdFlow.value = null
                interstitialAd.destroy()
            }

            override fun onAdDisplayed(ad: MaxAd) {
                Log.v(LOG_TAG, "loadInterstitial: onAdDisplayed: $ad")
            }

            override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
                Log.w(LOG_TAG, "loadInterstitial: onAdDisplayFailed: $error")

                interstitialAd.destroy()
            }

            override fun onAdHidden(ad: MaxAd) {
                Log.v(LOG_TAG, "loadInterstitial: onAdHidden: $ad")

                // The shown ad is not reused
                interstitialAd.destroy()
            }

            override fun onAdClicked(ad: MaxAd) {
                Log.v(LOG_TAG, "loadInterstitial: onAdClicked: $ad")
            }
        })

        interstitialAd.loadAd()
    }

    private fun showInterstitial() {
        val interstitialAd = interstitialAdFlow.value?.first
        if (interstitialAd != null) {
            interstitialAdFlow.value = null

            interstitialAd.showAd(this)
        } else {
            Toast.makeText(this, "Interstitial is not ready", Toast.LENGTH_SHORT).show()
        }
    }

    // endregion

    // region Rewarded

    private fun loadRewarded() {
        rewardedAdFlow.value = Pair(null, AdState.LOADING)

        val rewardedAd = MaxRewardedAd.getInstance(adUnits.rewardedAdUnitId)
        rewardedAd.setListener(object : MaxRewardedAdListener {
            override fun onAdLoaded(ad: MaxAd) {
                Log.v(LOG_TAG, "loadRewarded: onAdLoaded: $ad")

                if (isAllowedAd(ad)) {
                    rewardedAdFlow.value = Pair(rewardedAd, AdState.IDLE)
                } else {
                    rewardedAdFlow.value = null
                }
            }

            override fun onAdLoadFailed(adUnitId: String, error: MaxError) {
                Log.w(LOG_TAG, "loadRewarded: onAdLoadFailed: $error")

                rewardedAdFlow.value = null
            }

            override fun onAdDisplayed(ad: MaxAd) {
                Log.v(LOG_TAG, "loadRewarded: onAdDisplayed: $ad")
            }

            override fun onAdDisplayFailed(ad: MaxAd, error: MaxError) {
                Log.w(LOG_TAG, "loadRewarded: onAdDisplayFailed: $error")
            }

            override fun onAdHidden(ad: MaxAd) {
                Log.v(LOG_TAG, "loadRewarded: onAdHidden: $ad")
            }

            override fun onAdClicked(ad: MaxAd) {
                Log.v(LOG_TAG, "loadRewarded: onAdClicked: $ad")
            }

            override fun onUserRewarded(ad: MaxAd, reward: MaxReward) {
                Log.v(LOG_TAG, "loadRewarded: onUserRewarded: $reward")

                Toast.makeText(applicationContext, "User earned a reward", Toast.LENGTH_SHORT).show()
            }
        })

        rewardedAd.loadAd()
    }

    private fun showRewarded() {
        val rewardedAd = rewardedAdFlow.value?.first
        if (rewardedAd != null) {
            rewardedAdFlow.value = null

            rewardedAd.showAd(this)
        } else {
            Toast.makeText(this, "Rewarded is not ready", Toast.LENGTH_SHORT).show()
        }
    }

    // endregion

    // region Production ad check

    private fun adapterOf(ad: MaxAd): String? {
        val waterfall = ad.waterfall ?: return null
        for (responseInfo in waterfall.networkResponses) {
            if (responseInfo.adLoadState == MaxNetworkResponseInfo.AdLoadState.AD_LOADED) {
                return responseInfo.mediatedNetwork?.adapterClassName
            }
        }

        return null
    }

    private fun isTestAds(): Boolean = if (BuildConfig.FORCE_PRODUCTION_ADS) false else TEST_ADS

    private fun isAllowedAd(ad: MaxAd): Boolean {
        if (isTestAds() || adapterOf(ad) in ADAPTER_CLASSES) {
            return true
        }

        Toast.makeText(applicationContext, "Non-Start.io production ad skipped", Toast.LENGTH_SHORT).show()
        return false
    }

    // endregion

    // region Ad config

    private class AdUnits(
        val interstitialAdUnitId: String,
        val rewardedAdUnitId: String,
        val bannerAdUnitId: String,
        val mrecAdUnitId: String,
        val nativeAdUnitId: String,
    )

    // endregion

    // region Auxiliary Composable functions

    /**
     * Shows the view of a loaded ad. The view is detached from the parent it got on an earlier composition.
     */
    @Composable
    private fun AdView(modifier: Modifier, view: View) {
        AndroidView(
            modifier = modifier,
            factory = {
                (view.parent as? ViewGroup)?.removeView(view)
                view
            },
        )
    }

    @Composable
    private fun <T> LoadShowRow(
        helper: Helper,
        state: State<Pair<T?, AdState>?>,
        onLoad: () -> Unit,
        onShow: () -> Unit,
        text: String,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = spaceNormal)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = onLoad,
                enabled = helper.isLoadButtonEnabled(state),
            ) {
                ButtonText("Load\n$text")
            }
            Spacer(modifier = Modifier.width(spaceNormal))
            Button(
                modifier = Modifier.weight(1f),
                onClick = onShow,
                enabled = helper.isShowButtonEnabled(state),
            ) {
                ButtonText("Show\n$text")
            }
        }
    }

    @Composable
    private fun <T> LoadShowHideRow(
        helper: Helper,
        state: State<Pair<T?, AdState>?>,
        onLoad: () -> Unit,
        onShow: () -> Unit,
        onHide: () -> Unit,
        text: String,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = spaceNormal)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = onLoad,
                enabled = helper.isLoadButtonEnabled(state),
            ) {
                ButtonText("Load\n$text")
            }
            Spacer(modifier = Modifier.width(spaceNormal))
            Button(
                modifier = Modifier.weight(1f),
                onClick = onShow,
                enabled = helper.isShowButtonEnabled(state),
            ) {
                ButtonText("Show\n$text")
            }
            Spacer(modifier = Modifier.width(spaceNormal))
            Button(
                modifier = Modifier.weight(1f),
                onClick = onHide,
                enabled = helper.isHideButtonEnabled(state),
            ) {
                ButtonText("Hide\n$text")
            }
        }
    }

    @Composable
    private fun ButtonText(text: String) {
        Text(
            text = text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }

    @Composable
    private fun SingleLineText(text: String) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    // endregion
}
