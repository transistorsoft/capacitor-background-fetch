<p align="center">
  <img src="https://raw.githubusercontent.com/transistorsoft/assets/master/images/logos/transistor/transistor-logo-panel-ts.svg" alt="Background Fetch for Capacitor" width="635">
</p>

@transistorsoft/capacitor-background-fetch &middot; [![npm](https://img.shields.io/npm/v/@transistorsoft/capacitor-background-fetch?style=flat-square)](https://www.npmjs.com/package/@transistorsoft/capacitor-background-fetch)
==============================================================================

By [**Transistor Software**](http://transistorsoft.com), creators of [**Capacitor Background Geolocation**](http://www.transistorsoft.com/shop/products/capacitor-background-geolocation)

------------------------------------------------------------------------------

Background Fetch is a *very* simple plugin which attempts to awaken an app in the background about **every 15 minutes**, providing a short period of background running-time.  This plugin will execute your provided `callbackFn` whenever a background-fetch event occurs.

There is **no way** to increase the rate which a fetch-event occurs and this plugin sets the rate to the most frequent possible &mdash; you will **never** receive an event faster than **15 minutes**.  The operating-system will automatically throttle the rate the background-fetch events occur based upon usage patterns.  Eg: if user hasn't turned on their phone for a long period of time, fetch events will occur less frequently or if an iOS user disables background refresh they may not happen at all.

:new: Background Fetch now provides a [`scheduleTask`](https://fetch.transistorsoft.com/capacitor/BackgroundFetch#scheduletask) method for scheduling arbitrary "one-shot" or periodic tasks.

### iOS
- There is **no way** to increase the rate which a fetch-event occurs and this plugin sets the rate to the most frequent possible &mdash; you will **never** receive an event faster than **15 minutes**.  The operating-system will automatically throttle the rate the background-fetch events occur based upon usage patterns.  Eg: if user hasn't turned on their phone for a long period of time, fetch events will occur less frequently.
- [`scheduleTask`](https://fetch.transistorsoft.com/capacitor/BackgroundFetch#scheduletask) seems only to fire when the device is plugged into power.
- :warning: When your app is **terminated**, iOS *no longer fires events* &mdash; There is *no such thing* as **`stopOnTerminate: false`** for iOS.
- iOS can take *days* before Apple's machine-learning algorithm settles in and begins regularly firing events.  Do not sit staring at your logs waiting for an event to fire.  If your [*simulated events*](https://fetch.transistorsoft.com/capacitor/debugging) work, that's all you need to know that everything is correctly configured.
- If the user doesn't open your *iOS* app for long periods of time, *iOS* will **stop firing events**.

### Android
- The Android plugin provides a **Headless** mechanism allowing you to continue handling events even after app-termination (see [`enableHeadless`](https://fetch.transistorsoft.com/capacitor/BackgroundFetchConfig#enableheadless)).
- :warning: Android's WebView freezes your page a minute after your app leaves the screen. Up to 8.2.0, set **`android.useLegacyBridge: true`** in your Capacitor config, or your fetch and timeout callbacks wait until the user opens your app again. From 8.2.1, set it only if your callbacks await plugin calls. See [Android: the frozen page](#android-the-frozen-page).

-------------------------------------------------------------

# Contents

- :wrench: [Setup Guide](https://fetch.transistorsoft.com/capacitor/setup)
- :books: [API Documentation](https://fetch.transistorsoft.com/capacitor/BackgroundFetch)
- :rocket: [Examples](https://fetch.transistorsoft.com/capacitor/examples)
- :beetle: [Debugging](https://fetch.transistorsoft.com/capacitor/debugging)
- :open_file_folder: [Example App](./example)

## Installing the plugin

```bash
npm install @transistorsoft/capacitor-background-fetch
npx cap sync
```

### iOS: CocoaPods

Skip this if your iOS project uses Swift Package Manager, the default for new apps since Capacitor 8. If it uses CocoaPods (it has an `ios/App/Podfile`), add Transistor Software's specs repo and CocoaPods trunk at the top of `ios/App/Podfile`, then run `npx cap sync ios`:

```ruby
source 'https://specs.transistorsoft.com/'
source 'https://cdn.cocoapods.org/'
```

CocoaPods trunk has accepted no new versions since December 2, 2026, so TSBackgroundFetch versions after 4.2.1 are published to Transistor Software's own specs repo. Without the first line, CocoaPods stays on TSBackgroundFetch 4.2.1, with no error or warning. Keep the second line too: once a Podfile names a source, CocoaPods stops adding trunk by itself. Transistor Software's background-geolocation setup adds the same two lines: a Podfile that has them already needs nothing more. In an existing app, run `pod update TSBackgroundFetch` once, in `ios/App`, to take the latest version: `pod install` keeps the one in `Podfile.lock`.

`https://specs.transistorsoft.com/` is a CocoaPods CDN, like trunk's: `pod` downloads only the index files and podspecs it needs instead of cloning a git repo. `pod install` may warn *Found multiple specifications for `TSBackgroundFetch (4.2.1)`*: trunk and the CDN hold identical copies of 4.2.1, so the warning is harmless.

**Already using `source 'https://github.com/transistorsoft/Specs.git'`?** It serves the same podspecs and keeps working. To move to the CDN, replace that line with the one above and run `pod update TSBackgroundFetch` once, in `ios/App`: until then, `pod install` keeps your `Podfile.lock` on the git URL.

### iOS: one package manager

Get TSBackgroundFetch from one package manager only: Swift Package Manager or CocoaPods, never both in one app. An app that gets it from both carries two copies, which can crash it at launch.

`@transistorsoft/capacitor-background-geolocation` gets TSBackgroundFetch too: use its 9.8.0 or later. Like this plugin, it supports both Swift Package Manager and CocoaPods, so your iOS project installs the two plugins the same way. Its earlier versions require TSBackgroundFetch 4.1 or earlier, which this plugin no longer accepts.

<!-- (WO-017) Measured on WebView 153: the page froze 60 s after it was hidden, and Capacitor 8's addWebMessageListener events waited for the resume. -->
## Android: the frozen page

Android's WebView freezes your page **one minute** after your app leaves the screen (**five minutes** before WebView 143). The page stays frozen until the user opens your app again. A periodic fetch comes at most every 15 minutes, so most fetch events find the page frozen.

### `useLegacyBridge`

Capacitor's default bridge sends plugin events and the results of plugin calls with `addWebMessageListener`, and a frozen page receives none of them until it is shown again. With `android.useLegacyBridge: true`, Capacitor sends them with `evaluateJavascript`, which reaches a frozen page.

- **From 8.2.1,** this plugin sends its fetch and timeout events with `evaluateJavascript` itself, so they reach a frozen page on either bridge, and `finish(taskId)` reaches the native SDK at once. On the default bridge, the result of any plugin call your callbacks await (Preferences, Filesystem, CapacitorHttp, `finish()`'s own promise) still waits until the user opens your app. Set `useLegacyBridge` if your callbacks await plugin calls.
- **Up to 8.2.0,** set `useLegacyBridge` in any case: on the default bridge, your fetch and timeout callbacks wait for the user to open your app.

```typescript
// capacitor.config.ts
import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  // ...
  android: {
    useLegacyBridge: true,
  },
};

export default config;
```

Then run `npx cap sync android`. The setting changes the bridge for every plugin in your app. Capacitor describes it as using the legacy `addJavascriptInterface` "instead of the new and more secure `addWebMessageListener`" ([Capacitor configuration](https://capacitorjs.com/docs/config)).

### What runs in a frozen page

From 8.2.1, or with `useLegacyBridge` set, your fetch and timeout callbacks run in a frozen page, and so does the code they run synchronously. What they wait for does not come until the user opens your app again:

- timers (`setTimeout`, `setInterval`);
- network responses (`fetch()`, `XMLHttpRequest`);
- on Capacitor's default bridge, the results of plugin calls;
- the promises that wait on any of these.

So a callback that awaits a network request or a timer before it calls `finish(taskId)` does not finish while your app is in the background. From tsbackgroundfetch 4.1.2, if the task is still open 5 seconds after its timeout, the SDK finishes it and logs a warning in Logcat (tag `TSBackgroundFetch`). Before 4.1.2 the task stayed open: JobScheduler held a wake lock for it, and counted a task left open 10 minutes or more against your app as a timed-out job.

The timeout still comes, 60 seconds after the event. Call `finish(taskId)` in your timeout callback synchronously, before any `await`:

```typescript
await BackgroundFetch.configure({minimumFetchInterval: 15}, async (taskId) => {
  // In a frozen page, this await resolves only once the user opens the app.
  await fetch('https://example.com/data');
  BackgroundFetch.finish(taskId);
}, (taskId) => {
  // Finish at once: anything after an await waits for the user to open the app.
  BackgroundFetch.finish(taskId);
});
```

To see it for yourself, press **HOME**, wait more than a minute, then simulate a fetch event:

```bash
adb shell cmd jobscheduler run -f <your.application.id> 999
```

## Licence

The MIT License

Copyright (c) 2013 Chris Scott, Transistor Software <chris@transistorsoft.com>
http://transistorsoft.com

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
