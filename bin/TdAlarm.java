// td's reminder alarm: one exact Android alarm, owned by com.termux, that
// makes Termux run `td-tick --alarm`. `td install` builds this into
// ~/.cache/td/td-alarm.jar; td runs it under /system/bin/app_process as the
// Termux uid (the way $PREFIX/bin/am runs), so it talks to the activity and
// alarm services directly. Termux targets SDK 28, so Android 12 asks for no
// exact-alarm permission.
//
//   TdAlarm set SHIM EPOCH_MS   arm (replaces the previous alarm)
//   TdAlarm cancel SHIM         disarm
//   TdAlarm check               probe Android Binder signatures without side effects
//
// The alarm is the quiet kind (setExactAndAllowWhileIdle: no status-bar
// icon). Only one alarm is armed at a time; a second lead alarm 15 s earlier
// would hit Android Doze's 9-minute per-app allow-while-idle throttle and
// defer the real tick. Instead, `td tick --alarm` takes Termux's wake lock on
// entry and releases it when done.

import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.IBinder;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class TdAlarm {
    static final String PKG = "com.termux";
    static final String SERVICE = "com.termux.app.TermuxService";

    // ActivityManager.INTENT_SENDER_FOREGROUND_SERVICE
    static final int SENDER_FOREGROUND_SERVICE = 5;
    // PendingIntent.FLAG_*
    static final int UPDATE_CURRENT = 0x08000000, IMMUTABLE = 0x04000000,
            NO_CREATE = 0x20000000;
    // AlarmManager.RTC_WAKEUP, and the hidden flag setExactAndAllowWhileIdle()
    // passes.
    static final int RTC_WAKEUP = 0, ALLOW_WHILE_IDLE = 1 << 2;
    // Fixed request codes, so setting again replaces. REQ_WAKE is kept only to
    // cancel alarms armed by older versions.
    static final int REQ_FIRE = 7421, REQ_WAKE = 7422;

    public static void main(String[] args) throws Exception {
        try {
            if (args.length == 2 && args[0].equals("cancel")) {
                cancel(args[1]);
            } else if (args.length == 3 && args[0].equals("set")) {
                set(args[1], Long.parseLong(args[2]));
            } else if (args.length == 1 && args[0].equals("check")) {
                check();
            } else {
                System.err.println("usage: TdAlarm set SHIM EPOCH_MS\n"
                        + "       TdAlarm cancel SHIM\n"
                        + "       TdAlarm check");
                System.exit(2);
            }
        } catch (InvocationTargetException e) {
            // A refusal from system_server arrives wrapped; show the reason.
            System.err.println("TdAlarm: " + e.getCause());
            System.exit(1);
        }
    }

    static void set(String shim, long at) throws Exception {
        schedule(at, sender(REQ_FIRE, tickIntent(shim), UPDATE_CURRENT));
        cancelWake();
    }

    static void cancel(String shim) throws Exception {
        PendingIntent fire = sender(REQ_FIRE, tickIntent(shim), NO_CREATE);
        if (fire != null) {
            call(alarms(), "remove", fire, null);
        }
        cancelWake();
    }

    static void cancelWake() throws Exception {
        PendingIntent wake = sender(REQ_WAKE, wakeIntent(), NO_CREATE);
        if (wake != null) {
            call(alarms(), "remove", wake, null);
        }
    }

    static void check() throws Exception {
        sender(0, tickIntent("/td-check"), NO_CREATE);
        Object alarm = alarms();
        find(alarm, "set", 11);
        find(alarm, "remove", 2);
    }

    // What AlarmManager.setExactAndAllowWhileIdle() sends.
    static void schedule(long at, PendingIntent op) throws Exception {
        call(alarms(), "set", PKG, RTC_WAKEUP, at, 0L, 0L, ALLOW_WHILE_IDLE,
                op, null, null, null, null);
    }

    // TermuxService runs the shim in the background, as Termux:API's job
    // scheduler does.
    static Intent tickIntent(String shim) {
        Intent i = new Intent("com.termux.service_execute",
                Uri.parse("file://" + shim));
        i.setClassName(PKG, SERVICE);
        i.putExtra("com.termux.execute.background", true);
        i.putExtra("com.termux.execute.arguments", new String[] {"--alarm"});
        return i;
    }

    // Legacy wake-lock intent; kept only so cancelWake() can disarm older alarms.
    static Intent wakeIntent() {
        return new Intent("com.termux.service_wake_lock")
                .setClassName(PKG, SERVICE);
    }

    static PendingIntent sender(int request, Intent intent, int flags)
            throws Exception {
        int user = android.os.Process.myUid() / 100000;
        Object target = call(service("activity", "android.app.IActivityManager"),
                "getIntentSenderWithFeature", SENDER_FOREGROUND_SERVICE, PKG,
                null, null, null, request, new Intent[] {intent},
                new String[] {null}, flags | IMMUTABLE, null, user);
        if (target == null) {
            return null;
        }
        Constructor<PendingIntent> c = PendingIntent.class.getDeclaredConstructor(
                Class.forName("android.content.IIntentSender"));
        c.setAccessible(true);
        return c.newInstance(target);
    }

    static Object alarms() throws Exception {
        return service("alarm", "android.app.IAlarmManager");
    }

    static Object service(String name, String iface) throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, name);
        return Class.forName(iface + "$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, b);
    }

    static Method find(Object target, String name, int arity)
            throws NoSuchMethodException {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(name)
                    && m.getParameterTypes().length == arity) {
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(name + " with " + arity
                + " arguments");
    }

    // Calls a hidden binder method by name and argument count.
    static Object call(Object target, String name, Object... args)
            throws Exception {
        return find(target, name, args.length).invoke(target, args);
    }
}
