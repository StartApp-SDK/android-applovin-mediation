package com.applovin.mediation.adapters;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.applovin.mediation.adapter.MaxAdapterError;
import com.applovin.sdk.AppLovinSdkUtils.Size;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class StartIoMediationAdapterTest {
    @Test
    public void resolveError_reject_noFillWithNbr() {
        MaxAdapterError error = StartIoMediationAdapter.resolveError("no bid, nbr 2");

        assertEquals(MaxAdapterError.ERROR_CODE_NO_FILL, error.getCode());
        assertEquals(2, error.getMediatedNetworkErrorCode());
        assertEquals("no bid, nbr 2", error.getMediatedNetworkErrorMessage());
    }

    @Test
    public void resolveError_rejectWithoutCode_noFillWithMessage() {
        MaxAdapterError error = StartIoMediationAdapter.resolveError("no bid, nbr x");

        assertEquals(MaxAdapterError.ERROR_CODE_NO_FILL, error.getCode());
        assertEquals(0, error.getMediatedNetworkErrorCode());
        assertEquals("no bid, nbr x", error.getMediatedNetworkErrorMessage());
    }

    @Test
    public void resolveError_sourceNotDefined_internalError() {
        MaxAdapterError error = StartIoMediationAdapter.resolveError("source not defined");

        assertEquals(MaxAdapterError.ERROR_CODE_INTERNAL_ERROR, error.getCode());
        assertEquals("source not defined", error.getMediatedNetworkErrorMessage());
    }

    @Test
    public void resolveError_oldMessages() {
        assertSame(MaxAdapterError.UNSPECIFIED, StartIoMediationAdapter.resolveError(null));
        assertSame(MaxAdapterError.NO_FILL, StartIoMediationAdapter.resolveError("204"));
        assertSame(MaxAdapterError.NO_FILL, StartIoMediationAdapter.resolveError("Empty Response"));
        assertSame(MaxAdapterError.SERVER_ERROR, StartIoMediationAdapter.resolveError("error, status 503"));
        assertSame(MaxAdapterError.UNSPECIFIED, StartIoMediationAdapter.resolveError("other"));
    }

    @Test
    public void parseMinCpm_number() {
        assertEquals(1.5, StartIoMediationAdapter.parseMinCpm(1.5), 0);
        assertEquals(2, StartIoMediationAdapter.parseMinCpm(2), 0);
        assertEquals(0.25, StartIoMediationAdapter.parseMinCpm(" 0.25 "), 0);
    }

    @Test
    public void parseMinCpm_notNumber() {
        assertNull(StartIoMediationAdapter.parseMinCpm(null));
        assertNull(StartIoMediationAdapter.parseMinCpm(""));
        assertNull(StartIoMediationAdapter.parseMinCpm("abc"));
        assertNull(StartIoMediationAdapter.parseMinCpm("NaN"));
        assertNull(StartIoMediationAdapter.parseMinCpm(Double.POSITIVE_INFINITY));
        assertNull(StartIoMediationAdapter.parseMinCpm(true));
    }

    @Test
    public void parseMinCpm_notGreaterThanZero() {
        assertNull(StartIoMediationAdapter.parseMinCpm(0));
        assertNull(StartIoMediationAdapter.parseMinCpm("0.0"));
        assertNull(StartIoMediationAdapter.parseMinCpm(-1.0));
        assertEquals(0.001, StartIoMediationAdapter.parseMinCpm(0.001), 0);
    }

    @Test
    public void chooseAdUnitId() {
        assertEquals("placement", StartIoMediationAdapter.chooseAdUnitId("custom", "placement"));
        assertEquals("placement", StartIoMediationAdapter.chooseAdUnitId(null, "placement"));
        assertEquals("default", StartIoMediationAdapter.chooseAdUnitId("custom", "default"));
        assertEquals("custom", StartIoMediationAdapter.chooseAdUnitId("custom", null));
        assertEquals("custom", StartIoMediationAdapter.chooseAdUnitId("custom", " "));
        assertNull(StartIoMediationAdapter.chooseAdUnitId(null, null));
        assertNull(StartIoMediationAdapter.chooseAdUnitId(" ", ""));
    }

    @Test
    public void getMinCpm_anyCase() {
        assertEquals(1.0, StartIoMediationAdapter.getMinCpm(values("minCpm", "1")), 0);
        assertEquals(2.0, StartIoMediationAdapter.getMinCpm(values("mincpm", 2.0)), 0);
        assertEquals(3.0, StartIoMediationAdapter.getMinCpm(values("MINCPM", 3.0)), 0);
        assertNull(StartIoMediationAdapter.getMinCpm(values("minCPM", "x")));
        assertNull(StartIoMediationAdapter.getMinCpm(values("min_cpm", 1.0)));
    }

    @Test
    public void customValues_getString_anyCase() {
        assertEquals("150x150", values("NATIVEICONSIZE", "150x150").getString("nativeIconSize"));
        assertEquals("tag", values("adtag", "tag").getString("adTag"));
        assertNull(values("adTag", 1).getString("adTag"));
    }

    @Test
    public void customValues_getText_anyType() {
        assertEquals("tag", values("adtag", "tag").getText("adTag"));
        assertEquals("123", values("adTag", 123).getText("adTag"));
        assertEquals("1.5", values("adTag", 1.5).getText("adTag"));
        assertNull(values("other", "tag").getText("adTag"));
    }

    @Test
    public void imageSizeKeys_deprecatedKeysAsTheSdkCodes() {
        // nativeImageSize is the primary image, the main image; nativeSecondaryImageSize is the icon
        assertArrayEquals(new String[]{"nativeIconSize", "nativeSecondaryImageSize"}, StartIoMediationAdapter.ICON_SIZE_KEYS);
        assertArrayEquals(new String[]{"nativeMainImageSize", "nativeImageSize"}, StartIoMediationAdapter.MAIN_IMAGE_SIZE_KEYS);
    }

    @Test
    public void getMinCpm_minCpmFirst() {
        Map<String, Object> map = new HashMap<>();
        map.put("minCPM", 1.0);
        map.put("minCpm", 2.0);
        map.put("mincpm", 3.0);

        assertEquals(1.0, StartIoMediationAdapter.getMinCpm(new StartIoMediationAdapter.CustomValues(map)), 0);
    }

    @Test
    public void getMinCpm_invalidMinCpm_nextSpellingUsed() {
        Map<String, Object> map = new HashMap<>();
        map.put("minCPM", "x");
        map.put("mincpm", 3.0);

        assertEquals(3.0, StartIoMediationAdapter.getMinCpm(new StartIoMediationAdapter.CustomValues(map)), 0);
    }

    private static StartIoMediationAdapter.CustomValues values(String key, Object value) {
        Map<String, Object> map = new HashMap<>();
        map.put(key, value);
        return new StartIoMediationAdapter.CustomValues(map);
    }

    @Test
    public void parseImageSize_valid() {
        assertArrayEquals(new int[]{150, 150}, StartIoMediationAdapter.parseImageSize("150x150"));
        assertArrayEquals(new int[]{1200, 628}, StartIoMediationAdapter.parseImageSize(" 1200 X 628 "));
        assertArrayEquals(new int[]{836, 627}, StartIoMediationAdapter.parseImageSize("836 x627"));
        assertArrayEquals(new int[]{150, 150}, StartIoMediationAdapter.parseImageSize("150 150"));
        assertArrayEquals(new int[]{150, 150}, StartIoMediationAdapter.parseImageSize("150  150"));
        assertArrayEquals(new int[]{150, 150}, StartIoMediationAdapter.parseImageSize("150\u00D7150"));
        assertArrayEquals(new int[]{836, 627}, StartIoMediationAdapter.parseImageSize(" 836 \u00D7 627 "));
    }

    @Test
    public void parseImageSize_invalid() {
        assertNull(StartIoMediationAdapter.parseImageSize(""));
        assertNull(StartIoMediationAdapter.parseImageSize("150"));
        assertNull(StartIoMediationAdapter.parseImageSize("0x50"));
        assertNull(StartIoMediationAdapter.parseImageSize("50x0"));
        assertNull(StartIoMediationAdapter.parseImageSize("-1x50"));
        assertNull(StartIoMediationAdapter.parseImageSize("150*150"));
        assertNull(StartIoMediationAdapter.parseImageSize("150xx150"));
        assertNull(StartIoMediationAdapter.parseImageSize("1 50x150"));
        assertNull(StartIoMediationAdapter.parseImageSize("1.5x2"));
        assertNull(StartIoMediationAdapter.parseImageSize("999999x50"));
    }

    @Test
    public void resolveError_invalidImageSize_noFill() {
        MaxAdapterError error = StartIoMediationAdapter.resolveError("invalid image size: icon 0x50");

        assertEquals(MaxAdapterError.ERROR_CODE_NO_FILL, error.getCode());
        assertEquals("invalid image size: icon 0x50", error.getMediatedNetworkErrorMessage());
    }

    @Test
    public void isAdaptiveBanner_trueAsStringOrBoolean() {
        assertTrue(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", "true")));
        assertTrue(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", "TRUE")));
        assertTrue(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", true)));
    }

    @Test
    public void isAdaptiveBanner_otherwiseFalse() {
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(null));
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(Collections.emptyMap()));
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", "false")));
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", false)));
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", "yes")));
        assertFalse(StartIoMediationAdapter.isAdaptiveBanner(Collections.singletonMap("adaptive_banner", null)));
    }

    @Test
    public void chooseAdaptiveSize_anchored_anchoredSize() {
        Size anchored = new Size(411, 62);

        assertSame(anchored, StartIoMediationAdapter.chooseAdaptiveSize(411, anchored, false, 0));
        assertSame(anchored, StartIoMediationAdapter.chooseAdaptiveSize(411, anchored, false, 400));
    }

    @Test
    public void chooseAdaptiveSize_inline_widthAndMaxHeight() {
        assertEquals(new Size(360, 400), StartIoMediationAdapter.chooseAdaptiveSize(360, new Size(360, 56), true, 400));
    }

    @Test
    public void chooseAdaptiveSize_inlineWithoutMaxHeight_anchoredHeight() {
        assertEquals(new Size(360, 56), StartIoMediationAdapter.chooseAdaptiveSize(360, new Size(360, 56), true, 0));
        assertEquals(new Size(360, 56), StartIoMediationAdapter.chooseAdaptiveSize(360, new Size(360, 56), true, -1));
    }

    @Test
    public void chooseAdaptiveSize_inlineMrec_widthNotOfAnchoredSize() {
        // MaxAdFormat.getAdaptiveSize() gives the standard 300x250 for an MREC
        assertEquals(new Size(360, 250), StartIoMediationAdapter.chooseAdaptiveSize(360, new Size(300, 250), true, 0));
    }
}
