# CHANGELOG

## [8.2.1] &mdash; 2026-12-17
* [Changed] [Android] `configure()` resolves the status `status()` answers: `BackgroundFetch.STATUS_DENIED` (1) when the user has restricted the app's background activity (Android 9+), else `STATUS_AVAILABLE` (2). It resolved `STATUS_AVAILABLE` always. It still schedules the fetch, and does not reject as on iOS: from about a minute after a restricted app leaves the foreground, Android holds its fetch events, and runs them once the user lifts the restriction. `status()` answers `STATUS_DENIED` from tsbackgroundfetch 4.1.2, which the plugin's `4.1.+` default picks up. (WO-015)
* [Fixed] [Android] Fetch and timeout events reach your callbacks while your app is in the background, also without `android.useLegacyBridge`. A minute after the app leaves the screen (five minutes before WebView 143), Android's WebView freezes the page, and Capacitor's default bridge held the plugin's events there until the user opened the app again. The plugin now sends them with `evaluateJavascript`, which runs in a frozen page, and `finish(taskId)` reaches the native SDK from it at once. The default bridge still holds, until the user opens the app, the result of any plugin call a frozen page awaits, `finish()`'s promise included: keep `android.useLegacyBridge: true` if your callbacks await plugin calls. On either bridge, a frozen page holds timers and network responses, so call `finish(taskId)` in your timeout callback synchronously. (WO-017)
* [Fixed] `scheduleTask()` rejects with `[BackgroundFetch] TaskConfig.delay must be a number: …` when `delay` is missing or not a number. Its check never matched, so the delay reached native as `NaN`; on Android that threw a `NullPointerException` and crashed the app.
* [iOS] TSBackgroundFetch releases after 4.2.1 reach CocoaPods apps only through Transistor Software's specs repo: CocoaPods trunk has taken no new versions since 2026-12-02. If your app uses CocoaPods (it has an `ios/App/Podfile`), add at the top of `ios/App/Podfile`
  ```ruby
  source 'https://github.com/transistorsoft/Specs.git'
  source 'https://cdn.cocoapods.org/'
  ```
  then run `npx cap sync ios`, and `pod update TSBackgroundFetch` in `ios/App` once. Keep both lines: once a Podfile names a source, CocoaPods stops adding trunk by itself. Without the first, CocoaPods stays on TSBackgroundFetch 4.2.1, with no error or warning. Swift Package Manager apps, the default since Capacitor 8, need nothing. This corrects 8.2.0, which said CocoaPods apps stay on TSBackgroundFetch 4.2.x. A Podfile that has both lines already, for `@transistorsoft/capacitor-background-geolocation`, needs nothing more. (WO-001)
* [iOS] `@transistorsoft/capacitor-background-geolocation` 9.8.0 and later work with this plugin's 8.2.0 and later. They require TSLocationManager 4.9 or later, which accepts TSBackgroundFetch 4.2.1 and any later 4.x, and, like this plugin, support both Swift Package Manager and CocoaPods. An app that uses both can leave 8.1.4: upgrade both plugins, then, with CocoaPods, run `pod update TSLocationManager TSBackgroundFetch` in `ios/App` once. This corrects 8.2.0, which said to stay on 8.1.4. Get TSBackgroundFetch from one package manager only. (WO-001)

## [8.2.0] &mdash; 2026-11-17
* [Changed] [Android] `stop()` with no argument now cancels every task the SDK holds in the app's running process, as documented: the fetch task and the tasks scheduled with `scheduleTask()`. Until now it stopped only the fetch task on Android, and scheduled tasks kept running. To stop one task, pass its `taskId`. After `stop()`, a task you schedule reaches no `configure()` callback if it fires before you call `configure()` again: that fire is lost, not deferred. (WO-013)
* [iOS] Require TSBackgroundFetch 4.2 (iOS 15) or any later 4.x: `from: "4.2.0"` with Swift Package Manager (the Capacitor 8 default), `~> 4.2` with CocoaPods. Existing CocoaPods apps locked to TSBackgroundFetch 4.1.1 must run `pod update TSBackgroundFetch`. (WO-001)
* [iOS] Get TSBackgroundFetch from one package manager only. Swift Package Manager and CocoaPods must not both provide it in the same app.
  - CocoaPods Trunk becomes read-only on 2026-12-02, so CocoaPods apps stay on TSBackgroundFetch 4.2.x after that date.
  - Swift Package Manager apps keep getting new versions. (WO-001)
* [iOS] If your app also uses `@transistorsoft/capacitor-background-geolocation`, stay on 8.1.4, pinned exactly (`"@transistorsoft/capacitor-background-fetch": "8.1.4"`): a `^8.1.4` range installs 8.2.0 on your next `npm update` or fresh install. TSLocationManager 4.8.3, the latest, requires TSBackgroundFetch 4.1.x, so neither Swift Package Manager nor CocoaPods can resolve both. Upgrade once a TSLocationManager that accepts TSBackgroundFetch 4.2 is out and your `@transistorsoft/capacitor-background-geolocation` accepts it (9.7.2 takes TSLocationManager 4.8.x only). With CocoaPods, then run `pod update TSLocationManager TSBackgroundFetch`. (WO-001)
* [Android] A fetch that arrives after the app's Activity is destroyed while its process lives (for example after the app calls `finish()`) is now handled as headless. With `stopOnTerminate: true` it stops the task; with `stopOnTerminate: false` and `enableHeadless: true` it runs your `BackgroundFetchHeadlessTask`. Before, it was sent to the destroyed WebView, where it was lost, and its job was never finished. (WO-007)
* [Changed] `scheduleTask()` and `stop()` resolve `true`, as `@transistorsoft/background-fetch-types` declares; their return type is now `Promise<boolean>` (was `Promise<void>`). TypeScript code that types either method or its result as `Promise<void>` no longer compiles, nor does a test double for either that resolves with no value (for example `Promise.resolve()`). A plain `await` is unaffected. (WO-006)
* [iOS] `start()` resolves the `BackgroundFetchStatus` again, and rejects when background fetch is unavailable (Background App Refresh off), as it did before 7.1.0. Since 7.1.0 it resolved `undefined`, at once, and could not reject: on iOS, an `await BackgroundFetch.start()` without a `try` now throws when background fetch is unavailable. (WO-008)
* Require `@transistorsoft/background-fetch-types` 1.0.1 or later. Its 1.0.0 throws `ReferenceError: BackgroundFetch is not defined` when a build loads the package at run time (esbuild, Vite, or Babel or SWC compiling TypeScript one file at a time).

## [8.1.4] &mdash; 2026-10-29
* Fix missing proguard-rules.pro in files manifest of package.json

## [8.1.3] &mdash; 2026-04-21
* Remove proguard-android.txt

## [8.1.2] &mdash; 2026-04-15
* Remove obsolete local tsbackgroundfetch.aar / TSBackgroundFetch.xcframework

## [8.1.1] &mdash; 2026-04-15
* Update native ios/android libs to latest 4.1.0

## [8.1.0] &mdash; 2026-04-14
* [Changed] TypeScript type definitions now provided by shared [`@transistorsoft/background-fetch-types`](https://www.npmjs.com/package/@transistorsoft/background-fetch-types) package.
* [Changed] Simplified README with links to new [Documentation Site](https://fetch.transistorsoft.com/capacitor).

## [8.0.1] &mdash; 2026-03-23
- Bump Capacitor deps to v8

## [8.0.0] &mdash; 2026-01-12
* Update package dependencies for Capacitor 8.
* Import `TSBackgroundFetch` from SPM / Cocoapods; `tslocationmanager` from mavencentral.

## [7.1.0] &mdash; 2025-07-31
* [iOS] Implement Swift Package Manager (SPM)

## [7.0.1] &mdash; 2024-02-05
* Fix plugin buildscript.

## [7.0.0] &mdash; 2025-02-05
* [Android] Upgrade to Capacitor v7

## [6.0.2] &mdash; 2024-12-03
* [Android] Remove Android Setup Step for `proguard-rules.pro`.  The plugin is able to automatically apply its `proguard-rules`.

## [6.0.1] &mdash; 2024-09-06
* [Android] Update default version for `androidx.lifecycle:lifecycle-runtime` to `2.7.0`.
* [Android] Remove dependency `androidx.appcompat:appcompat` (no longer required).

## [6.0.0] &mdash; 2024-04-26
* Ugrade to Capacitor v6.

## [5.2.5] &mdash; 2024-04-22
* [iOS] Code-sign `TSBackgroundFetch.xcframework` with new Apple Organization (*9224-2932 Quebec Inc*) certificate.

## [5.2.4] &mdash; 2024-03-28
* [iOS] Add `ios/Resources` to package.json or npm publish ignores the new Privacy Manifest.

## [5.2.3] &mdash; 2024-03-28
* [iOS] codesign `TSBackgroundFetch`
* [iOS] Add PrivacyInfo -> TSBackgroundFetch.xcframework

## [5.2.2] &mdash; 2024-03-19
* [iOS] Implement new [iOS Privacy Manifest](https://developer.apple.com/documentation/bundleresources/privacy_manifest_files?language=objc)

## [5.2.0] &mdash; 2024-03-15
* [iOS] Only allow registration of `BGProcessingTasks` (*Permitted background task scheduler identifiers*) in `Info.plist` which are prefixed with `com.transistorsoft`.  Any other task identifier will be ignored.

## [5.1.1] &mdash; 2023-08-20
* [Android] Detect and dispose of duplicate events.  Android `JobService` has a bug for devices running <= Android M where multiple `backgrou
nd-fetch` events could fire within the same second.

## [5.1.0] &mdash; 2023-07-31
* [Android] Android 14 (SDK 34) support..
* [Android] Android 14 support:  When using `forceAlarmManager: true`, you must now optionally add the permission `android.permission.SCHEDULE_EXACT_ALARM` to your `AndroidManifest` to schedule **exact** alarms.  Otherwise `AlarmManager` will use **in-exact** alarms.
:open_file_folder: `AndroidManifest`
```xml
<manifest>
    <!-- [background-fetch] OPTIONAL:  allows forceAlarmManager: true to use exact alarms -->
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" android:maxSdkVersion="33" />
    .
    .
    .
</manifest>
```

## [5.0.0] &mdash; 2023-05-10
* Capacitor 5 support.

## [1.0.4] &mdash; 2023-05-03
* [Android] Gradle v8 now requires `namespace` attribute in gradle files.

## [1.0.3] &mdash; 2023-02-21
* [Android] log the jobId in `adb logcat` so that developers can simulate execution of `scheduleTask`:
```console
adb shell cmd jobscheduler run -f com.transistorsoft.backgroundfetch.capacitor.demo {jobId_here}
```
* Update /example to use latest @capacitor/cli:
```console
💊   Capacitor Doctor  💊

Latest Dependencies:

  @capacitor/cli: 4.6.3
  @capacitor/core: 4.6.3
  @capacitor/android: 4.6.3
  @capacitor/ios: 4.6.3

Installed Dependencies:

  @capacitor/cli: 4.6.3
  @capacitor/core: 4.6.3
  @capacitor/android: 4.6.3
  @capacitor/ios: 4.6.3
```

## [1.0.2] &mdash; 2022-11-11
* Update peerDependencies `"@capacitor/core": "^4.0.0"`.

## [1.0.1] &mdash; 2022-10-11
* [Android] Use `LifecycleManager` for modern headless-detection instead of legacy mechanism requiring permission `GET_TASKS`.

## [1.0.0] &mdash; 2022-04-06
* [Android] Update for Android 12:  add new required permission android.permission.SCHEDULE_EXACT_ALARM

## [0.0.6] &mdash; 2021-06-30
* [Changed][Android] Allow multiple calls to .configure to allow re-configuring the fetch task.  Existing task will be cancelled and a new periodic fetch task re-scheduled according to new config.
* [Changed][Android] Ignore initial fetch task fired immediately.
* [Changed][Android] `android:exported="false"` on `BootReceiver` to resolve reported security analysis.

## [0.0.5] &mdash; 2021-06-08
- Re-name iOS class Plugin -> BackgroundGeolocationModule.  Was a name collision with generic name.
- Specify `static_framework = true` in podspec.

## [0.0.4] &mdash; 2021-06-05
- Sanity-check delay provided to scheduleTask in JS API is a number.  Attempt to parseInt when not.

## [0.0.3] &mdash; 2021-06-02
- Initial Capacitor Beta Version
