package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.applovin.mediation.MaxAdFormat;
import com.applovin.mediation.adapter.parameters.MaxAdapterParameters;
import com.applovin.sdk.AppLovinSdk;
import com.applovin.sdk.AppLovinSdkUtils.Size;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * {@link StartIoMediationAdapter#resolveAdViewSize} with the real helpers of {@code MediationAdapterBase}. The local
 * extra parameters are those that {@code MaxAdViewImpl} of AppLovin SDK 13.2.0-13.7.1 sets from
 * {@code MaxAdViewConfiguration}: {@code adaptive_banner} {@code "true"}, {@code adaptive_banner_type}
 * {@code "anchored"} or {@code "inline"}, {@code adaptive_banner_width} and
 * {@code inline_adaptive_banner_max_height} as {@code Integer}. A failure means that the helpers of a new AppLovin SDK
 * read these parameters in another way.
 */
@RunWith(AndroidJUnit4.class)
public class AdaptiveAdViewSizeTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final StartIoMediationAdapter adapter = new StartIoMediationAdapter(AppLovinSdk.getInstance(context));

    @Test
    public void notAdaptive_standardSize() {
        MaxAdapterParameters parameters = parameters(new HashMap<>());

        assertEquals(new Size(320, 50), adapter.resolveAdViewSize(parameters, MaxAdFormat.BANNER, context));
        assertEquals(new Size(300, 250), adapter.resolveAdViewSize(parameters, MaxAdFormat.MREC, context));
    }

    @Test
    public void typeWithoutAdaptiveBanner_standardSize() {
        Map<String, Object> extras = new HashMap<>();
        extras.put("adaptive_banner_type", "inline");
        extras.put("adaptive_banner_width", 320);
        extras.put("inline_adaptive_banner_max_height", 100);

        assertEquals(new Size(320, 50), adapter.resolveAdViewSize(parameters(extras), MaxAdFormat.BANNER, context));
    }

    @Test
    public void bannerAnchored_anchoredSizeOfWidth() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("anchored", 320, null)), MaxAdFormat.BANNER, context);

        assertEquals(MaxAdFormat.BANNER.getAdaptiveSize(320, context), size);
    }

    @Test
    public void bannerInline_widthAndMaxHeight() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("inline", 320, 100)), MaxAdFormat.BANNER, context);

        assertEquals(new Size(320, 100), size);
    }

    @Test
    public void bannerInlineWithoutMaxHeight_anchoredHeight() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("inline", 320, null)), MaxAdFormat.BANNER, context);

        assertEquals(new Size(320, MaxAdFormat.BANNER.getAdaptiveSize(320, context).getHeight()), size);
    }

    @Test
    public void inlineWithoutWidth_widthOfScreen() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("inline", null, 100)), MaxAdFormat.BANNER, context);

        assertTrue("width: " + size.getWidth(), size.getWidth() > 0);
        assertEquals(100, size.getHeight());
    }

    @Test
    public void mrecAnchored_standardSize() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("anchored", 360, null)), MaxAdFormat.MREC, context);

        assertEquals(new Size(300, 250), size);
    }

    @Test
    public void mrecInline_widthAndMaxHeight() {
        Size size = adapter.resolveAdViewSize(parameters(adaptive("inline", 360, 300)), MaxAdFormat.MREC, context);

        assertEquals(new Size(360, 300), size);
    }

    private static Map<String, Object> adaptive(String type, Integer widthDp, Integer inlineMaxHeightDp) {
        Map<String, Object> result = new HashMap<>();
        result.put("adaptive_banner", "true");
        result.put("adaptive_banner_type", type);

        if (widthDp != null) {
            result.put("adaptive_banner_width", widthDp);
        }

        if (inlineMaxHeightDp != null) {
            result.put("inline_adaptive_banner_max_height", inlineMaxHeightDp);
        }

        return result;
    }

    private static MaxAdapterParameters parameters(Map<String, Object> localExtras) {
        return FakeParameters.create(Collections.singletonMap("getLocalExtraParameters", localExtras));
    }
}
