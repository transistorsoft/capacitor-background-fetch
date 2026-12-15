package com.transistorsoft.bgfetch.capacitor;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.transistorsoft.tsbackgroundfetch.BackgroundFetch;
import com.transistorsoft.tsbackgroundfetch.BackgroundFetchConfig;
import com.transistorsoft.tsbackgroundfetch.LifecycleManager;

import org.json.JSONException;

import java.lang.ref.WeakReference;

@CapacitorPlugin(name = "BackgroundFetch")
public class BackgroundFetchPlugin extends Plugin {
    public static final String TAG = "BackgroundFetchPlugin";

    // (WO-017) fetch and timeout reach the page as this window event (src/index.ts listens for it), never through
    // notifyListeners: Capacitor answers a listener through addWebMessageListener's postMessage, which a page the
    // WebView has frozen (a minute after the app leaves the screen) holds until the app is shown again.
    // triggerWindowJSEvent runs evaluateJavascript, which runs in a frozen page.
    private static final String WINDOW_EVENT_FETCH = "BackgroundFetch.fetch";
    private static final String HEADLESS_CLASSNAME = "BackgroundFetchHeadlessTask";
    private static final String FETCH_TASK_ID     = "capacitor-background-fetch";

    @Override
    public void load() {
        super.load();

        Log.d(TAG, "load");
        // Poke BackgroundFetch to come alive.
        BackgroundFetch.getInstance(getContext());
    }

    // (WO-007) The BridgeActivity resumed most recently.  Static because each BridgeActivity has its own Bridge and its own
    // instance of this plugin; weak so that it never keeps a destroyed Activity alive.
    private static WeakReference<Activity> sResumedActivity = new WeakReference<>(null);

    @Override
    protected void handleOnResume() {
        super.handleOnResume();
        sResumedActivity = new WeakReference<>(getActivity());
        // (WO-007) A BridgeActivity is on screen, so the app is not headless.  ProcessLifecycleOwner sends no ON_START
        // when the new Activity resumes within 700 ms of the old one's pause, so nothing else clears the flag then.
        LifecycleManager.getInstance().setHeadless(false);
    }

    @Override
    protected void handleOnDestroy() {
        // (WO-007) Only the bridge sees its Activity destroyed in a live process: ProcessLifecycleOwner never sends
        // ON_DESTROY.  Unless the SDK goes headless here, the next fetch goes to this destroyed Bridge's listeners,
        // and nothing finishes it.  getActivity() is this Bridge's own Activity, the one being destroyed.  Two destroys
        // are not a termination:
        // - a configuration-change recreation (WO-003): a new Bridge follows at once;
        // - the destroy of an Activity that is no longer the one resumed last: when an app restarts itself, the new
        //   Activity resumes before the old one is destroyed, and its page is on screen.  React Native ignores that
        //   destroy too: it acts only on its current Activity.
        Activity activity = getActivity();
        if (activity != null && activity == sResumedActivity.get() && !activity.isChangingConfigurations()) {
            LifecycleManager.getInstance().setHeadless(true);
        }
        super.handleOnDestroy();
    }

    @PluginMethod
    public void configure(PluginCall call) {
        JSObject params = call.getObject("options");

        BackgroundFetch adapter = getAdapter();

        BackgroundFetch.Callback callback = new BackgroundFetch.Callback() {
            @Override public void onFetch(String taskId) {
                sendFetchEvent(taskId, false);
            }
            @Override public void onTimeout(String taskId) {
                sendFetchEvent(taskId, true);
            }
        };
        try {
            adapter.configure(buildConfig(params)
                    .setTaskId(FETCH_TASK_ID)
                    .setIsFetchTask(true)
                    .build(), callback);
            JSObject result = new JSObject();
            // (WO-015) The SDK's status, as start() and status() answer: STATUS_DENIED when the user has restricted
            // the app's background activity.  The fetch task is scheduled either way.
            result.put("status", adapter.status());
            call.resolve(result);
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void start(PluginCall call) {
        BackgroundFetch adapter = getAdapter();
        adapter.start(FETCH_TASK_ID);

        JSObject result = new JSObject();
        result.put("status", adapter.status());
        call.resolve(result);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        String taskId = call.getString("taskId");
        // (WO-013) No taskId: hand the SDK null, as the types and docs say and as this plugin's iOS side does.
        // stop(null) cancels the fetch task and every scheduleTask() task this process holds.  It used to be mapped to
        // this plugin's own fetch taskId, which stopped the fetch task alone on Android.
        BackgroundFetch adapter = getAdapter();
        adapter.stop(taskId);
        call.resolve();
    }

    @PluginMethod
    public void scheduleTask(PluginCall call) {
        JSObject params = call.getObject("options");
        BackgroundFetch adapter = getAdapter();
        try {
            adapter.scheduleTask(buildConfig(params).build());
            call.resolve();
        } catch (JSONException e) {
            e.printStackTrace();
            call.reject(e.getMessage());
        }
    }

    @PluginMethod
    public void finish(PluginCall call) {
        String taskId = call.getString("taskId");
        BackgroundFetch adapter = getAdapter();
        adapter.finish(taskId);
        call.resolve();
    }

    @PluginMethod
    public void status(PluginCall call) {
        JSObject result = new JSObject();
        result.put("status", getAdapter().status());
        call.resolve(result);
    }

    private BackgroundFetchConfig.Builder buildConfig(JSObject options) throws JSONException {
        BackgroundFetchConfig.Builder config = new BackgroundFetchConfig.Builder();
        if (options.has(BackgroundFetchConfig.FIELD_MINIMUM_FETCH_INTERVAL)) {
            config.setMinimumFetchInterval(options.getInt(BackgroundFetchConfig.FIELD_MINIMUM_FETCH_INTERVAL));
        }
        if (options.has(BackgroundFetchConfig.FIELD_TASK_ID)) {
            config.setTaskId(options.getString(BackgroundFetchConfig.FIELD_TASK_ID));
        }
        if (options.has(BackgroundFetchConfig.FIELD_DELAY)) {
            Integer delay = options.getInteger(BackgroundFetchConfig.FIELD_DELAY);
            config.setDelay(delay.longValue());
        }
        if (options.has(BackgroundFetchConfig.FIELD_STOP_ON_TERMINATE)) {
            config.setStopOnTerminate(options.getBoolean(BackgroundFetchConfig.FIELD_STOP_ON_TERMINATE));
        }
        if (options.has(BackgroundFetchConfig.FIELD_FORCE_ALARM_MANAGER)) {
            config.setForceAlarmManager(options.getBoolean(BackgroundFetchConfig.FIELD_FORCE_ALARM_MANAGER));
        }
        if (options.has(BackgroundFetchConfig.FIELD_START_ON_BOOT)) {
            config.setStartOnBoot(options.getBoolean(BackgroundFetchConfig.FIELD_START_ON_BOOT));
        }
        if (options.has("enableHeadless") && options.getBoolean("enableHeadless")) {
            config.setJobService(getHeadlessClassName());
        }
        if (options.has(BackgroundFetchConfig.FIELD_REQUIRED_NETWORK_TYPE)) {
            config.setRequiredNetworkType(options.getInt(BackgroundFetchConfig.FIELD_REQUIRED_NETWORK_TYPE));
        }
        if (options.has(BackgroundFetchConfig.FIELD_REQUIRES_BATTERY_NOT_LOW)) {
            config.setRequiresBatteryNotLow(options.getBoolean(BackgroundFetchConfig.FIELD_REQUIRES_BATTERY_NOT_LOW));
        }
        if (options.has(BackgroundFetchConfig.FIELD_REQUIRES_CHARGING)) {
            config.setRequiresCharging(options.getBoolean(BackgroundFetchConfig.FIELD_REQUIRES_CHARGING));
        }
        if (options.has(BackgroundFetchConfig.FIELD_REQUIRES_DEVICE_IDLE)) {
            config.setRequiresDeviceIdle(options.getBoolean(BackgroundFetchConfig.FIELD_REQUIRES_DEVICE_IDLE));
        }
        if (options.has(BackgroundFetchConfig.FIELD_REQUIRES_STORAGE_NOT_LOW)) {
            config.setRequiresStorageNotLow(options.getBoolean(BackgroundFetchConfig.FIELD_REQUIRES_STORAGE_NOT_LOW));
        }
        if (options.has(BackgroundFetchConfig.FIELD_PERIODIC)) {
            config.setPeriodic(options.getBoolean(BackgroundFetchConfig.FIELD_PERIODIC));
        }
        return config;
    }

    /** (WO-017) WINDOW_EVENT_FETCH, with the taskId and whether it is the timeout. */
    private void sendFetchEvent(String taskId, boolean timeout) {
        JSObject event = new JSObject();
        event.put("taskId", taskId);
        event.put("timeout", timeout);
        getBridge().triggerWindowJSEvent(WINDOW_EVENT_FETCH, event.toString());
    }

    private String getHeadlessClassName() {
        return getContext().getPackageName() + "." + HEADLESS_CLASSNAME;
    }

    private BackgroundFetch getAdapter() {
        return BackgroundFetch.getInstance(getContext());
    }
}
