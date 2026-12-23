package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.test.annotation.UiThreadTest;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.applovin.mediation.adapter.MaxAdapterError;
import com.applovin.mediation.adapter.listeners.MaxNativeAdAdapterListener;
import com.applovin.mediation.nativeAds.MaxNativeAd;
import com.applovin.mediation.nativeAds.MaxNativeAdView;
import com.applovin.mediation.nativeAds.MaxNativeAdViewBinder;
import com.applovin.sdk.R;
import com.startapp.sdk.ads.nativead.NativeAdDetails;
import com.startapp.sdk.adsbase.model.AdDetails;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * {@link StartIoMediationAdapter.MaxStartAppNativeAd} with a {@link NativeAdDetails} of the Start.io SDK, and a
 * {@link MaxNativeAdView} of the AppLovin MAX native template layout ({@link #TEMPLATE_LAYOUTS}).
 */
@RunWith(AndroidJUnit4.class)
public class MaxStartAppNativeAdTest {
    /**
     * The names of the MAX native template layout: {@code max_native_ad_template_1} in AppLovin SDK 13.7.1,
     * {@code max_native_ad_medium_template_1} in 13.2.0; the first one found is used.
     */
    private static final String[] TEMPLATE_LAYOUTS = {"max_native_ad_template_1", "max_native_ad_medium_template_1"};

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    private final Bitmap icon = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888);

    private final Bitmap mainImage = Bitmap.createBitmap(1200, 628, Bitmap.Config.ARGB_8888);

    @Test
    @UiThreadTest
    public void assets_iconAndMainImage() {
        MaxNativeAd ad = createAd();

        assertSame(icon, ((BitmapDrawable) ad.getIcon().getDrawable()).getBitmap());

        ImageView mediaView = (ImageView) ad.getMediaView();
        assertSame(mainImage, ((BitmapDrawable) mediaView.getDrawable()).getBitmap());
        assertEquals(ImageView.ScaleType.FIT_CENTER, mediaView.getScaleType());
    }

    @Test
    @UiThreadTest
    public void prepareForInteraction_clickableViewsAndMainImage() {
        MaxNativeAd ad = createAd();
        MaxNativeAdView view = createView(ad);
        List<View> clickableViews = view.getClickableViews();
        List<View> clickableViewsBefore = new ArrayList<>(clickableViews);

        assertTrue(ad.prepareForInteraction(clickableViews, view));

        assertFalse(clickableViewsBefore.isEmpty());
        for (View clickableView : clickableViewsBefore) {
            assertTrue(clickableView.hasOnClickListeners());
        }
        assertTrue(ad.getMediaView().hasOnClickListeners());
        assertFalse(view.hasOnClickListeners());
        assertEquals(clickableViewsBefore, clickableViews);
    }

    @Test
    @UiThreadTest
    public void prepareForInteraction_noClickableViews_containerClickable() {
        MaxNativeAd ad = createAd(null);
        FrameLayout container = new FrameLayout(context);

        assertTrue(ad.prepareForInteraction(new ArrayList<>(), container));

        assertTrue(container.hasOnClickListeners());
    }

    @NonNull
    private MaxNativeAd createAd() {
        return createAd(mainImage);
    }

    @NonNull
    private MaxNativeAd createAd(@Nullable Bitmap mainImage) {
        // the second argument is used only to send a click
        NativeAdDetails nativeAdDetails = new NativeAdDetails(new AdDetails(), null) {
            {
                setImageBitmap(mainImage);
                setSecondaryImageBitmap(icon);
            }
        };

        return new StartIoMediationAdapter.MaxStartAppNativeAd(context, nativeAdDetails, new EmptyListener());
    }

    /**
     * @return the view that {@code new MaxNativeAdView(ad, templateType, context)} builds, with the layout of the
     * MAX native template set explicitly
     */
    @NonNull
    private MaxNativeAdView createView(@NonNull MaxNativeAd ad) {
        MaxNativeAdViewBinder binder = new MaxNativeAdViewBinder.Builder(templateLayout())
                .setTitleTextViewId(R.id.applovin_native_title_text_view)
                .setAdvertiserTextViewId(R.id.applovin_native_advertiser_text_view)
                .setBodyTextViewId(R.id.applovin_native_body_text_view)
                .setCallToActionButtonId(R.id.applovin_native_cta_button)
                .setIconImageViewId(R.id.applovin_native_icon_image_view)
                .setOptionsContentViewGroupId(R.id.applovin_native_options_view)
                .setStarRatingContentViewGroupId(R.id.applovin_native_star_rating_view)
                .setMediaContentViewGroupId(R.id.applovin_native_media_content_view)
                .build();

        return new MaxNativeAdView(ad, binder, context);
    }

    /**
     * @return the first layout of {@link #TEMPLATE_LAYOUTS} that the AppLovin SDK has; by name, because the
     * SDK renamed it
     */
    @SuppressLint("DiscouragedApi")
    @LayoutRes
    private int templateLayout() {
        for (String name : TEMPLATE_LAYOUTS) {
            int id = context.getResources().getIdentifier(name, "layout", context.getPackageName());
            if (id != 0) {
                return id;
            }
        }

        throw new AssertionError("no MAX native template layout of " + Arrays.toString(TEMPLATE_LAYOUTS));
    }

    private static class EmptyListener implements MaxNativeAdAdapterListener {
        @Override
        public void onNativeAdLoaded(MaxNativeAd maxNativeAd, Bundle bundle) {
        }

        @Override
        public void onNativeAdLoadFailed(MaxAdapterError maxAdapterError) {
        }

        @Override
        public void onNativeAdDisplayed(Bundle bundle) {
        }

        @Override
        public void onNativeAdClicked() {
        }

        @Override
        public void onNativeAdClicked(Bundle bundle) {
        }
    }
}
