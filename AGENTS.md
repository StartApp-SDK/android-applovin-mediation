Instructions for AI coding agents that integrate or test the Start.io adapter for AppLovin MAX. The setup in the Start.io portal and the MAX dashboard, the two test switches and the manual test are in [README.md](README.md); read its section Testing before a change of test settings or an answer about missing Start.io ads.

## 1. Terms

1. Ad Unit ID: the ID of an Ad Unit in the Start.io portal (README.md, section Set up Start.io); in the MAX dashboard it is the `Placement ID` of the Start.io network. Its older name is ad tag: the Start.io SDK takes it in `AdPreferences.setAdTag()`. Use the term Ad Unit ID.

## 2. Rules

1. A test follows README.md, section Test on a phone.
2. To turn MAX test mode off in a demo app for a test, pass `-PFORCE_PRODUCTION_ADS=true` to Gradle instead of a change of `TEST_ADS` in the code: it is the same switch, and it overrides `TEST_ADS`.

## 3. Test a demo app on a phone

1. `adb devices` lists the phone; with more than one device, set `ANDROID_SERIAL=<serial>`.
2. Build and install with MAX test mode off: `./gradlew :app-java:installDebug -PFORCE_PRODUCTION_ADS=true` (or `:app-compose:installDebug`).
3. The adapter logs through the logger of the AppLovin SDK, which drops the log lines of the adapter, at any level, without AppLovin verbose logging; the AppLovin SDK writes some of its own lines without it. The demo apps turn it on with `AppLovinSdk.getInstance(context).getSettings().setVerboseLogging(true)` before the initialization of the AppLovin SDK; another app does the same, only in a test build.
4. Read the log with `adb logcat -s AppLovinSdk`. After each load:
   4.1. a line with `Test request by`, which names the test switch and the production Ad Unit ID that is replaced with a test one: MAX called the Start.io adapter, and the adapter asked Start.io for a test ad. The adapter gets this Ad Unit ID only from the mediation of MAX. So when it is the Ad Unit ID that the publisher set, and the load ends with a Start.io test ad, the integration works, and the same Ad Unit should get production Start.io ads in the production build;
   4.2. no such line: MAX did not call the Start.io adapter for this load (another network of the waterfall served it, or MAX test mode is on).
   4.3. a line with `the ad is not loaded`: the setup of the Ad Unit is not valid (README.md, section Set up AppLovin MAX).
5. To see a production Start.io ad, which breaks section 2, rule 1, do it only when the publisher asks for it: remove `StartAppSDK.setTestAdsEnabled(true)` from the build, and keep MAX test mode off.

## 4. Known behaviour of AppLovin MAX

1. In MAX test mode a load of a MAX test ad sometimes fails with no fill, without a cause on the side of the app or the adapter; a new load may succeed. With AppLovin verbose logging the line `NO FILL received` lists the answer of each network; most answer `2051 "Please set test mode for guaranteed fill"` even when the log says `Test Mode On: true`.
2. AppLovin SDK 13.7.x logs `Unknown ad format: REWARDED_INTER` right after every failed load of any format; it is a defect of the AppLovin SDK and not the cause of the failure.
