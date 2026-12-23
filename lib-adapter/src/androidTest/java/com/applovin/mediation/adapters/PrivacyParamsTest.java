package com.applovin.mediation.adapters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.applovin.mediation.adapter.parameters.MaxAdapterParameters;
import com.startapp.sdk.adsbase.StartAppSDK;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashMap;
import java.util.Map;

/**
 * {@link StartIoMediationAdapter#copyPrivacyParams} with the real storage of the Start.io SDK. Each test starts with
 * empty app data (orchestrator, {@code clearPackageData}).
 */
@RunWith(AndroidJUnit4.class)
public class PrivacyParamsTest {
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test
    public void notSet_nothingWritten() {
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(null, null));

        SharedPreferences extras = StartAppSDK.getExtras(context);
        assertFalse(extras.contains("medPas"));
        assertFalse(extras.contains("medCCPA"));
    }

    @Test
    public void consentGiven_sellAllowed() {
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(true, false));

        assertExtras(true, false);
    }

    @Test
    public void consentRefused_doNotSell() {
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(false, true));

        assertExtras(false, true);
    }

    @Test
    public void changed_newValuesWritten() {
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(true, false));
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(false, true));

        assertExtras(false, true);
    }

    @Test
    public void notSetLater_valuesKept() {
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(true, false));
        StartIoMediationAdapter.copyPrivacyParams(context, parameters(null, null));

        assertExtras(true, false);
    }

    private void assertExtras(boolean medPas, boolean medCcpa) {
        Map<String, ?> extras = StartAppSDK.getExtras(context).getAll();
        assertEquals(medPas, extras.get("medPas"));
        assertEquals(medCcpa, extras.get("medCCPA"));
    }

    private static MaxAdapterParameters parameters(@Nullable Boolean hasUserConsent, @Nullable Boolean isDoNotSell) {
        Map<String, Object> results = new HashMap<>();
        results.put("hasUserConsent", hasUserConsent);
        results.put("isDoNotSell", isDoNotSell);
        return FakeParameters.create(results);
    }
}
