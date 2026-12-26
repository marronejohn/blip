package au.com.jmarrone.blip;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import java.util.Calendar;
import java.util.HashSet;

public class BlipService extends NotificationListenerService {

    static final String[] TARGETS = {
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging"
    };
    static final long CAP_MS = 30L * 60 * 1000;
    static final String CHANNEL_ID = "blip_wake";
    static final int WAKE_NOTIF_ID = 101;

    static Context app;
    static final HashSet<String> unread = new HashSet<String>();
    static Handler handler;
    static View dot;
    static ObjectAnimator anim;
    static PowerManager.WakeLock partial;
    static long capUntil = 0L;
    static long testUntil = 0L;
    static int builtColor = 0;
    static int builtInterval = 0;
    static boolean running = false;
    static boolean channelReady = false;

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("blip", Context.MODE_PRIVATE);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        app = this;
        if (handler == null) handler = new Handler(Looper.getMainLooper());
    }

    @Override
    public void onListenerConnected() {
        try {
            StatusBarNotification[] act = getActiveNotifications();
            if (act != null) {
                for (StatusBarNotification n : act) {
                    if (isTarget(n)) unread.add(n.getKey());
                }
            }
            if (!unread.isEmpty()) {
                capUntil = System.currentTimeMillis() + CAP_MS;
                kick();
            }
        } catch (Throwable t) {
        }
    }

    static boolean isTarget(StatusBarNotification n) {
        String p = n.getPackageName();
        for (String t : TARGETS) {
            if (t.equals(p)) return true;
        }
        return false;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!isTarget(sbn)) return;
        unread.add(sbn.getKey());
        capUntil = System.currentTimeMillis() + CAP_MS;
        kick();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (!isTarget(sbn)) return;
        unread.remove(sbn.getKey());
        if (unread.isEmpty() && System.currentTimeMillis() >= testUntil) stop();
    }

    public static void test(Context c, int seconds) {
        app = c.getApplicationContext();
        testUntil = System.currentTimeMillis() + seconds * 1000L;
        if (capUntil < testUntil) capUntil = testUntil;
        kick();
    }

    static void kick() {
        if (handler == null) handler = new Handler(Looper.getMainLooper());
        if (running) return;
        running = true;
        handler.post(tick);
    }

    static void stop() {
        running = false;
        try {
            app.sendBroadcast(new Intent("au.com.jmarrone.blip.STOP_WAKE").setPackage(app.getPackageName()));
        } catch (Throwable t) {
        }
        if (handler != null) handler.removeCallbacks(tick);
        if (partial != null && partial.isHeld()) partial.release();
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
        if (app != null) {
            try {
                NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
                nm.cancel(WAKE_NOTIF_ID);
            } catch (Throwable t) {
            }
        }
        if (dot != null) {
            try {
                ((WindowManager) app.getSystemService(Context.WINDOW_SERVICE)).removeView(dot);
            } catch (Throwable t) {
            }
            dot = null;
            builtColor = 0;
            builtInterval = 0;
        }
    }

    static Runnable tick = new Runnable() {
        public void run() {
            try {
                step();
            } catch (Throwable t) {
            }
            if (!running) return;
            int interval = 2;
            try {
                interval = prefs(app).getInt("interval", 2);
            } catch (Throwable t) {
            }
            handler.postDelayed(tick, interval * 1000L);
        }
    };

    static void step() {
        if (app == null) return;
        long now = System.currentTimeMillis();
        boolean active = !unread.isEmpty() || now < testUntil;
        if (!active || (capUntil > 0 && now > capUntil)) {
            stop();
            return;
        }

        SharedPreferences p = prefs(app);
        int interval = p.getInt("interval", 2);
        int color = p.getInt("color", 0xFF4C9AFF);
        boolean wakeMode = p.getBoolean("wake", false);
        boolean quietOn = p.getBoolean("quiet", false);

        boolean quiet = false;
        if (quietOn) {
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            quiet = (h >= 22 || h < 7);
        }

        PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
        boolean screenOn = pm.isInteractive();
        boolean show = !quiet && (wakeMode || screenOn);

        if (show) {
            ensureDot(app, color);
            ensureAnim(interval);
            dot.setVisibility(View.VISIBLE);
            if (wakeMode && !screenOn) wakeScreen(pm, Math.min(interval, 2) * 1000L);
            if (wakeMode) ensurePartial(pm);
        } else {
            if (dot != null) dot.setVisibility(View.GONE);
            if (partial != null && partial.isHeld()) partial.release();
        }
    }

    static void ensurePartial(PowerManager pm) {
        if (partial == null) partial = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "blip:blink");
        if (!partial.isHeld()) partial.acquire();
    }

    static void wakeScreen(PowerManager pm, long ms) {
        try {
            PowerManager.WakeLock w = pm.newWakeLock(
                PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP
                    | PowerManager.ON_AFTER_RELEASE, "blip:flash");
            w.acquire(ms);
        } catch (Throwable t) {
        }
        postWakeNotification();
    }

    static void postWakeNotification() {
        try {
            NotificationManager nm = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
            ensureChannel(nm);
            nm.cancel(WAKE_NOTIF_ID);
            Intent i = new Intent(app, TurnScreenOnActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi = PendingIntent.getActivity(app, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(app, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentText("Blip: blinking")
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .setOngoing(false)
                .build();
            nm.notify(WAKE_NOTIF_ID, n);
            if (handler != null) handler.postDelayed(new Runnable() {
                public void run() {
                    try {
                        NotificationManager nm2 = (NotificationManager) app.getSystemService(Context.NOTIFICATION_SERVICE);
                        nm2.cancel(WAKE_NOTIF_ID);
                    } catch (Throwable t) {
                    }
                }
            }, 2000L);
        } catch (Throwable t) {
        }
    }

    static void ensureChannel(NotificationManager nm) {
        if (channelReady) return;
        try {
            NotificationChannel ch = nm.getNotificationChannel(CHANNEL_ID);
            if (ch != null && ch.getLockscreenVisibility() != Notification.VISIBILITY_SECRET) {
                nm.deleteNotificationChannel(CHANNEL_ID);
                ch = null;
            }
            if (ch == null) {
                ch = new NotificationChannel(CHANNEL_ID, "Blip wake",
                    NotificationManager.IMPORTANCE_HIGH);
            }
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
            nm.createNotificationChannel(ch);
            channelReady = true;
        } catch (Throwable t) {
        }
    }

    static void ensureDot(Context c, int color) {
        if (dot != null) {
            if (builtColor != color) {
                try {
                    ((GradientDrawable) dot.getBackground()).setColor(color);
                } catch (Throwable t) {
                }
                builtColor = color;
            }
            return;
        }
        float d = c.getResources().getDisplayMetrics().density;
        int size = Math.round(14 * d);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(color);
        View v = new View(c);
        v.setBackground(gd);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = Math.round(10 * d);
        lp.y = Math.round(40 * d);
        ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).addView(v, lp);
        dot = v;
        builtColor = color;
        builtInterval = 0;
    }

    static void ensureAnim(int interval) {
        if (anim != null) {
            if (builtInterval == interval) return;
            anim.cancel();
            anim = null;
        }
        anim = ObjectAnimator.ofFloat(dot, "alpha", 1.0f, 0.12f);
        anim.setDuration(interval * 1000L);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.start();
        builtInterval = interval;
    }
}
