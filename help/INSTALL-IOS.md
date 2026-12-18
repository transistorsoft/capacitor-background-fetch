# iOS Setup (REQUIRED)

### With `yarn`

```bash
$ yarn add @transistorsoft/capacitor-background-fetch
$ npx cap sync
```

### With `npm`
```bash
$ npm install --save @transistorsoft/capacitor-background-fetch
$ npx cap sync
```

## CocoaPods

Skip this if your iOS project uses Swift Package Manager, the default for new apps since Capacitor 8. If it uses CocoaPods (it has an `ios/App/Podfile`), add Transistor Software's specs repo and CocoaPods trunk at the top of `ios/App/Podfile`, then run `npx cap sync ios`:

```ruby
source 'https://specs.transistorsoft.com/'
source 'https://cdn.cocoapods.org/'
```

CocoaPods trunk has accepted no new versions since December 2, 2026, so TSBackgroundFetch versions after 4.2.1 are published to Transistor Software's own specs repo. Without the first line, CocoaPods stays on TSBackgroundFetch 4.2.1, with no error or warning. Keep the second line too: once a Podfile names a source, CocoaPods stops adding trunk by itself. Transistor Software's background-geolocation setup adds the same two lines: a Podfile that has them already needs nothing more. In an existing app, run `pod update TSBackgroundFetch` once, in `ios/App`, to take the latest version: `pod install` keeps the one in `Podfile.lock`.

`https://specs.transistorsoft.com/` is a CocoaPods CDN, like trunk's: `pod` downloads only the index files and podspecs it needs instead of cloning a git repo. `pod install` may warn *Found multiple specifications for `TSBackgroundFetch (4.2.1)`*: trunk and the CDN hold identical copies of 4.2.1, so the warning is harmless.

**Already using `source 'https://github.com/transistorsoft/Specs.git'`?** It serves the same podspecs and keeps working. To move to the CDN, replace that line with the one above and run `pod update TSBackgroundFetch` once, in `ios/App`: until then, `pod install` keeps your `Podfile.lock` on the git URL.

## Configure Background Capabilities

- Open your XCode project with `npx cap open ios`.
- Select the root of your project.  Select **Capabilities** tab.  Enable **Background Modes** and enable the following mode:

- [x] *Background fetch*
- [x] *Background processing* (:new: __iOS 13+__; Only if you intend to use `BackgroundFetch.scheduleTask`)

![](https://dl.dropboxusercontent.com/s/9vik5kxoklk63ob/ios-setup-background-modes.png?dl=1)


## Configure `Info.plist` (:new: __iOS 13+__)
1.  Open your `Info.plist` and add the key *"Permitted background task scheduler identifiers"*

![](https://dl.dropboxusercontent.com/s/t5xfgah2gghqtws/ios-setup-permitted-identifiers.png?dl=1)

2.  Add the **required identifier `com.transistorsoft.fetch`**.

![](https://dl.dropboxusercontent.com/s/kwdio2rr256d852/ios-setup-permitted-identifiers-add.png?dl=1)

3.  If you intend to execute your own custom tasks via **`BackgroundFetch.scheduleTask`**, you must add those custom identifiers as well.  For example, if you intend to execute a custom **`taskId: 'com.transistorsoft.customtask'`**, you must add the identifier **`com.transistorsoft.customtask`** to your *"Permitted background task scheduler identifiers"*, as well.

:warning: A task identifier can be any string you wish, but it **MUST** be prefixed with `com.transistorsoft.`.

```javascript
BackgroundFetch.scheduleTask({
  taskId: 'com.transistorsoft.customtask',
  delay: 60 * 60 * 1000  //  In one hour (milliseconds)
});
```

## `AppDelegate.swift` (:new: __iOS 13+__)

- Edit your __`AppDelegate.swift`__ and add the following code:

```diff
import UIKit
import Capacitor
+import TSBackgroundFetch

@UIApplicationMain
class AppDelegate: UIResponder, UIApplicationDelegate {

    var window: UIWindow?

    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        // Override point for customization after application launch.

+       // [capacitor-background-fetch]
+       let fetchManager = TSBackgroundFetch.sharedInstance();
+       fetchManager?.didFinishLaunching();

        return true
    }

+   // [capacitor-background-fetch]
+   func application(_ application: UIApplication, performFetchWithCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void) {
+       print("BackgroundFetchPlugin AppDelegate received fetch event");
+       let fetchManager = TSBackgroundFetch.sharedInstance();
+       fetchManager?.perform(completionHandler: completionHandler, applicationState: application.applicationState);
+   }
```
