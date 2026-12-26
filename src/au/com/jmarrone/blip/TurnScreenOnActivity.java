package au.com.jmarrone.blip;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

public class TurnScreenOnActivity extends Activity {

    static final String STOP_WAKE = "au.com.jmarrone.blip.STOP_WAKE";

    Handler h;
    Runnable done;
    BroadcastReceiver stopper;
    ObjectAnimator pulse;
    GradientDrawable dotBg;

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        // hide the wake notification the instant the wake screen is up;
        // it only needs to exist long enough to fire the full-screen intent
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.cancel(BlipService.WAKE_NOTIF_ID);
        } catch (Throwable t) {
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);

        int col = 0xFF4C9AFF;
        try {
            col = getSharedPreferences("blip", MODE_PRIVATE).getInt("color", 0xFF4C9AFF);
        } catch (Throwable e) {
        }
        View dot = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(col);
        dotBg = g;
        dot.setBackground(g);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(14), dp(14));
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.rightMargin = dp(10);
        lp.topMargin = dp(40);
        root.addView(dot, lp);

        pulse = ObjectAnimator.ofFloat(dot, View.ALPHA, 1.0f, 0.12f);
        pulse.setDuration(900L);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.start();

        setContentView(root);

        stopper = new BroadcastReceiver() {
            public void onReceive(Context c, Intent i) {
                finish();
            }
        };
        IntentFilter f = new IntentFilter(STOP_WAKE);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stopper, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stopper, f);
        }

        h = new Handler(Looper.getMainLooper());
        done = new Runnable() {
            public void run() {
                finish();
            }
        };
        h.postDelayed(done, 300000L);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setShowWhenLocked(true);
        setTurnScreenOn(true);
        // hide the wake notification the instant the wake screen is up;
        // it only needs to exist long enough to fire the full-screen intent
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.cancel(BlipService.WAKE_NOTIF_ID);
        } catch (Throwable t) {
        }
        if (dotBg != null) {
            try {
                dotBg.setColor(getSharedPreferences("blip", MODE_PRIVATE)
                    .getInt("color", 0xFF4C9AFF));
            } catch (Throwable e) {
            }
        }
        if (h != null && done != null) {
            h.removeCallbacks(done);
            h.postDelayed(done, 300000L);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (h != null && done != null) h.removeCallbacks(done);
        if (pulse != null) pulse.cancel();
        if (stopper != null) {
            try {
                unregisterReceiver(stopper);
            } catch (Throwable t) {
            }
            stopper = null;
        }
    }
}
