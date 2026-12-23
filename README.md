# Start.io mediation adapter for AppLovin MAX

This library lets you serve ads to your apps from the Start.io (formerly StartApp) network via AppLovin MAX mediation.

## Supported formats

- Banner 320x50
- Banner 300x250 (Medium Rectangle)
- Interstitial
- Rewarded Video
- Native

## Set up Start.io

1. [Open a Publisher account][1]
2. [Add an App][2]
3. Make sure that the menu **Ad Units** is available for your account; if it is not, ask your Start.io account manager to turn it on. On the page **Ad Units** find the **App ID** (under the app name) and the **Ad Unit ID** (column `ID`) of your app, or create new Ad Units with **Create Ad Unit**.
![Ad Units, App ID, Ad Unit ID](images/step0.png)

## Set up project

Add a dependency on the Start.io mediation adapter for AppLovin MAX:

```groovy
dependencies {
    // noinspection GradleDependency
    implementation 'io.start:applovin-mediation:4.0+'
}
```

## Set up AppLovin MAX

1. Add the Start.io network as a custom network for mediation. Navigate to Mediation -> Manage -> Networks and click the corresponding button.

![Step 1](/images/step1.png)

2. Set `Network Type` to `SDK` and fill in the other parameters:

**Custom Network Name**

```
Start.io
```

**iOS Adapter Class Name**

```
StartioAppLovinAdapter
```

**Android / Fire OS Adapter Class Name**

```
com.applovin.mediation.adapters.StartIoMediationAdapter
```

![Step 2](/images/step2.png)

3. Configure the newly added network to work with your Ad Units. Navigate to Mediation -> Manage -> Ad Units.

Then choose an Ad Unit you want to use with Start.io and scroll down to the section `Custom Networks`.

Turn on the switch `Status`, so that it is green.

The field `App ID` is required, even though the dashboard marks it as optional.

**Important**: Use the same App ID from the Start.io portal for all Ad Units of one app.

The field `Placement ID` is required: put the **Ad Unit ID** from the Start.io portal.

**Important**: An Ad Unit with an empty `Placement ID` loads no ads: the load fails with `INVALID_CONFIGURATION`, and no request is sent to Start.io.

The field `CPM Price`: this value determines the order in which adapters are traversed in the waterfall. It must match `minCPM` in the field `Custom Parameters`, so that Start.io takes its correct place in your waterfall and you get the most revenue: for example, `7.5` and `{"minCPM": 7.5}`.

The field `Custom Parameters` is required: a JSON object with `minCPM`, the minimum CPM of the ad, a number greater than 0, for example `{"minCPM": 1.5}`. See [Custom parameters](#custom-parameters).

**Important**: An Ad Unit without `minCPM` greater than 0 loads no ads: the load fails with `INVALID_CONFIGURATION`, and no request is sent to Start.io.

![Step 3](/images/step3.png)

## Custom parameters

The field `Custom Parameters` of an Ad Unit takes a JSON object:

```json
{
    "minCPM": "number", // required, greater than 0
    "nativeIconSize": "string", // optional, the minimum size of the icon of a native ad, for example "150x150"
    "nativeMainImageSize": "string" // optional, the minimum size of the main image of a native ad, for example "836x627"
}
```

A size is the width and the height in pixels, both greater than 0, with `x` between them. A value that is not a valid size is ignored, and the Start.io SDK uses its default size: 50x50 for the icon, 267x200 for the main image.

The keys `nativeImageSize` (the main image) and `nativeSecondaryImageSize` (the icon) are deprecated: they take the same values, and `nativeIconSize` and `nativeMainImageSize` take precedence over them.

`minCPM` is a number or a string with a number, for example `1.5` or `"1.5"`.

## Testing

The demo apps [app-java](/app-java) (Java, XML layouts) and [app-compose](/app-compose) (Kotlin, Jetpack Compose) are complete working apps. Change the SDK key (`SDK_KEY`) and the ad unit IDs (`INTERSTITIAL_AD_UNIT_ID`, `REWARDED_AD_UNIT_ID`, `BANNER_AD_UNIT_ID`, `MREC_AD_UNIT_ID`, `NATIVE_AD_UNIT_ID`) at the top of the `MainActivity` of [app-java](/app-java/src/main/java/com/example/startiodemo/applovin/java/MainActivity.java) or [app-compose](/app-compose/src/main/kotlin/com/example/startiodemo/applovin/compose/MainActivity.kt), then build and run the app to make sure your integration is working correctly. Both apps have the same application ID, `com.example.startiodemo.applovin`, so on a device one replaces the other.

### Two test switches

They are independent: a test uses both, as [Test on a phone](#test-on-a-phone) says.

1. **AppLovin MAX test mode.** MAX turns it on for a test device (an advertising ID passed to `setTestDeviceAdvertisingIds`), and always on an emulator.

   **Important**: in MAX test mode the ads do not go through the mediation setup of your Ad Units in the MAX dashboard (your waterfall). MAX serves its own test ads, so this mode does not check your waterfall, and the Start.io adapter is usually not called. This is how AppLovin MAX works, not a defect of the adapter.

   In the demo apps the constant `TEST_ADS` in `MainActivity` switches MAX test mode: `true` makes the device a MAX test device, `false` keeps MAX test mode off.

2. **Start.io test ads:** `StartAppSDK.setTestAdsEnabled(true)`. Start.io always returns a test ad, so a test does not depend on the fill of real ads, and test impressions do not go to the statistics of your Start.io Ad Units. Use it for every test: never test with production Start.io ads. Remove the call only in the production build of your app.

The adapter honors both switches: when MAX marks a request as a test, or Start.io test ads are on, the adapter asks Start.io for a test ad.

### Test on a phone

The aim is to check your real waterfall with Start.io test ads.

1. Use a real phone (see [Two test switches](#two-test-switches)).
2. MAX dashboard: an Ad Unit with the network Start.io, set up as [Set up AppLovin MAX](#set-up-applovin-max) says.
3. App: a demo app with your SDK key and Ad Unit IDs, or your own app.
   - MAX test mode off: `TEST_ADS = false`; in your own app, no advertising ID in `setTestDeviceAdvertisingIds`.
   - `StartAppSDK.setTestAdsEnabled(true)` is kept.
4. Load and show each format. MAX goes through your waterfall; when it reaches Start.io, a Start.io test ad is shown. With MAX test mode off, the demo apps show only the ads served by the Start.io adapter.
5. When no Start.io ad comes:
   - the load fails with `INVALID_CONFIGURATION`: see [Set up AppLovin MAX](#set-up-applovin-max);
   - the toast `Non-Start.io production ad skipped`: another network of your waterfall served the ad before Start.io.
6. The "Open Mediation Debugger" button in the demo apps opens the AppLovin Mediation Debugger, which shows the networks and the adapters that MAX sees in the app.

 [1]: https://support.start.io/hc/en-us/articles/202766673
 [2]: https://support.start.io/hc/en-us/articles/202766743
