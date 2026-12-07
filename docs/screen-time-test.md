# Screen Time API Test

Week of Sep 17. Goal: make sure Android lets us see which app is open, because the whole lock feature depends on that.

## Plan for the lock

1. **Usage access** (`PACKAGE_USAGE_STATS`) lets us read `UsageStatsManager`. From that we get the app currently in the foreground and how long each app was used today.
2. **Display over other apps** (`SYSTEM_ALERT_WINDOW`) lets us put the lock screen on top of a blocked app. Android 10+ blocks starting activities from the background without it.
3. Later (Nov 5) a foreground service checks the top app about once a second. If it's on the blocked list and `bank` is 0, it shows the lock screen.

Both permissions have to be turned on by the user in Settings; the app can't ask with a normal popup. The **Lock** tab has **Grant** buttons that open the correct settings page.

## How to run it

The original test screen (a **Screen time API test** button on the Lock tab) was removed once the real lock was built, since the lock uses the same API calls. It's still in the git history (`lock/UsgT.kt`). To check the API now:

1. Run the app, sign in, and go to the **Lock** tab.
2. Tap **Grant** for usage access and display over other apps, and turn Lock-In on in each settings page.
3. Pick an app under **Choose apps**, turn **Locking** on, and make sure the earned time is 0.
4. Open that app. The lock screen should appear within about a second, which means the app in the foreground was detected.

Code: `lock/Usg.kt` (API calls) and `lock/LkSvc.kt` (the service that uses them).

## Results

Tested on the Android Studio emulator.

| | |
|---|---|
| Phone / Android version | Pixel emulator (sdk_gphone16k_x86_64), Android 17 / API 37 |
| Usage access works | Yes. Grant opens the Usage access page and the app sees it as allowed |
| Overlay permission works | Yes. The lock screen opens on top of a blocked app (Chrome) |
| Recent app shows up after switching | Yes. The lock service picks up a newly opened app within about 1 second |
| Today's usage matches Digital Wellbeing | Not checked. Totals used to count time from before midnight (one app showed 24h at 5 PM), fixed Sep 30 by adding up open/close events since midnight |
| Notes | The emulator had a second display turned on, which put Lock-In and other apps on different screens. Turn it off when testing. Notifications are off by default on Android 13+, so the lock notification only shows after the user allows it |
