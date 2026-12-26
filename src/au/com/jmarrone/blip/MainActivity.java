package au.com.jmarrone.blip;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    static final int[] COLORS = {
        0xFF4C9AFF, 0xFF34C759, 0xFFFFD60A, 0xFFFF6B5E,
        0xFF9CC9FF, 0xFF8FE8A8, 0xFFFFE97A, 0xFFFFA69E,
        0xFFBF5AF2, 0xFFDCAFF9, 0xFF32D4E8, 0xFFFFFFFF
    };
    static final int GLOW_ID = 1001;
    static final int WAKE_ID = 1002;

    TextView notifStatus;
    TextView overlayStatus;
    TextView fullscreenStatus;
    TextView notifEnabledStatus;
    TextView intervalLabel;
    Button[] swatches = new Button[COLORS.length];
    int selectedColorIndex;

    LinearLayout.LayoutParams MW(int topMargin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = topMargin;
        return p;
    }

    LinearLayout.LayoutParams MW(int topMargin, int height) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, height);
        p.topMargin = topMargin;
        return p;
    }

    SharedPreferences p() {
        return getSharedPreferences("blip", MODE_PRIVATE);
    }

    LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        float d = getResources().getDisplayMetrics().density;
        c.setPadding(Math.round(16 * d), Math.round(16 * d), Math.round(16 * d), Math.round(16 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFF6F7F9);
        bg.setCornerRadius(16 * d);
        c.setBackground(bg);
        return c;
    }

    TextView cardTitle(LinearLayout card, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setTypeface(null, Typeface.BOLD);
        t.setTextColor(0xFF1F1F1F);
        card.addView(t);
        return t;
    }

    TextView body() {
        TextView t = new TextView(this);
        t.setTextSize(14);
        t.setTextColor(0xFF5F6368);
        return t;
    }

    Button solidButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(16);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1A56DB);
        bg.setCornerRadius(12 * d);
        b.setBackground(bg);
        b.setPadding(0, Math.round(12 * d), 0, Math.round(12 * d));
        return b;
    }

    Button outlineButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(0xFF1A56DB);
        b.setTextSize(16);
        b.setTypeface(null, Typeface.BOLD);
        b.setAllCaps(false);
        float d = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(12 * d);
        bg.setStroke(Math.round(2 * d), 0xFF1A56DB);
        b.setBackground(bg);
        b.setPadding(0, Math.round(12 * d), 0, Math.round(12 * d));
        return b;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final float d = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.WHITE);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(Math.round(20 * d), Math.round(20 * d), Math.round(20 * d), Math.round(32 * d));
        scroll.addView(page,
            new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        if (checkSelfPermission("android.permission.POST_NOTIFICATIONS")
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }

        TextView title = new TextView(this);
        title.setText("Blip");
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF1F1F1F);
        page.addView(title);

        TextView sub = body();
        sub.setText("Blinking notification light for Messages");
        page.addView(sub, MW(Math.round(4 * d)));

        // Notification access card
        LinearLayout c1 = card();
        cardTitle(c1, "Notification access");
        notifStatus = body();
        notifStatus.setText("Not granted yet");
        c1.addView(notifStatus, MW(Math.round(4 * d)));
        Button b1 = solidButton("Grant in Settings");
        b1.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            }
        });
        c1.addView(b1, MW(Math.round(12 * d), Math.round(48 * d)));
        page.addView(c1, MW(Math.round(24 * d)));

        // Overlay card
        LinearLayout c2 = card();
        cardTitle(c2, "Display over other apps");
        overlayStatus = body();
        overlayStatus.setText("Not granted yet");
        c2.addView(overlayStatus, MW(Math.round(4 * d)));
        Button b2 = solidButton("Grant in Settings");
        b2.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            }
        });
        c2.addView(b2, MW(Math.round(12 * d), Math.round(48 * d)));
        page.addView(c2, MW(Math.round(16 * d)));

        // Full-screen wake card
        LinearLayout c6 = card();
        cardTitle(c6, "Full-screen wake");
        fullscreenStatus = body();
        fullscreenStatus.setText("Not granted yet");
        c6.addView(fullscreenStatus, MW(Math.round(4 * d)));
        Button b6 = solidButton("Grant in Settings");
        b6.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())));
            }
        });
        c6.addView(b6, MW(Math.round(12 * d), Math.round(48 * d)));

        notifEnabledStatus = body();
        notifEnabledStatus.setText("Checking...");
        c6.addView(notifEnabledStatus, MW(Math.round(8 * d)));
        Button b6b = outlineButton("Allow notifications");
        b6b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent ni = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                ni.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                startActivity(ni);
            }
        });
        c6.addView(b6b, MW(Math.round(12 * d), Math.round(48 * d)));
        page.addView(c6, MW(Math.round(16 * d)));


        // Mode card
        LinearLayout c3 = card();
        cardTitle(c3, "Mode");
        RadioGroup mode = new RadioGroup(this);
        RadioButton glow = new RadioButton(this);
        glow.setId(GLOW_ID);
        glow.setText("Glow: blink while the screen is on");
        glow.setTextColor(0xFF1F1F1F);
        RadioButton wake = new RadioButton(this);
        wake.setId(WAKE_ID);
        wake.setText("Wake and blink: light the screen when it is off");
        wake.setTextColor(0xFF1F1F1F);
        mode.addView(glow);
        mode.addView(wake);
        if (p().getBoolean("wake", false)) wake.setChecked(true); else glow.setChecked(true);
        mode.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            public void onCheckedChanged(RadioGroup g, int checkedId) {
                boolean w = checkedId == WAKE_ID;
                p().edit().putBoolean("wake", w).apply();
                if (w) Toast.makeText(MainActivity.this,
                    "Wake and blink uses battery. Glow stays the light default.",
                    Toast.LENGTH_LONG).show();
            }
        });
        c3.addView(mode, MW(Math.round(8 * d)));
        TextView modeNote = body();
        modeNote.setText("When the screen is off and AOD is on, the system AOD sits above every app, so Blip cannot draw over it. The AOD icon is your screen-off cue in Glow mode.");
        modeNote.setTextSize(12);
        c3.addView(modeNote, MW(Math.round(8 * d)));
        page.addView(c3, MW(Math.round(16 * d)));

        // Style card
        LinearLayout c4 = card();
        cardTitle(c4, "Blink");
        intervalLabel = body();
        intervalLabel.setTextColor(0xFF1F1F1F);
        intervalLabel.setText("Blink interval: " + p().getInt("interval", 2) + "s");
        c4.addView(intervalLabel, MW(Math.round(8 * d)));
        SeekBar seek = new SeekBar(this);
        seek.setMax(9);
        seek.setProgress(p().getInt("interval", 2) - 1);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                int interval = progress + 1;
                p().edit().putInt("interval", interval).apply();
                intervalLabel.setText("Blink interval: " + interval + "s");
            }
            public void onStartTrackingTouch(SeekBar s) {
            }
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        c4.addView(seek, MW(Math.round(8 * d), Math.round(36 * d)));

        TextView colourLabel = body();
        colourLabel.setText("Colour");
        colourLabel.setTextColor(0xFF1F1F1F);
        c4.addView(colourLabel, MW(Math.round(16 * d)));
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        selectedColorIndex = -1;
        LinearLayout row = null;
        for (int i = 0; i < COLORS.length; i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rp.topMargin = i == 0 ? 0 : Math.round(8 * d);
                rows.addView(row, rp);
            }
            final int idx = i;
            Button sw = new Button(this);
            LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(
                Math.round(44 * d), Math.round(44 * d));
            swp.rightMargin = Math.round(8 * d);
            sw.setLayoutParams(swp);
            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.OVAL);
            gd.setColor(COLORS[i]);
            sw.setBackground(gd);
            sw.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    selectedColorIndex = idx;
                    p().edit().putInt("colorIndex", idx).putInt("color", COLORS[idx]).apply();
                    markSwatches();
                }
            });
            row.addView(sw);
            swatches[i] = sw;
        }
        selectedColorIndex = p().getInt("colorIndex", 0);
        markSwatches();
        c4.addView(rows, MW(Math.round(8 * d)));
        page.addView(c4, MW(Math.round(16 * d)));

        // Extras card
        LinearLayout c5 = card();
        cardTitle(c5, "Extras");
        CheckBox quiet = new CheckBox(this);
        quiet.setText("Quiet hours (10pm to 7am): no blinking");
        quiet.setTextColor(0xFF1F1F1F);
        quiet.setChecked(p().getBoolean("quiet", false));
        quiet.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                p().edit().putBoolean("quiet", isChecked).apply();
            }
        });
        c5.addView(quiet, MW(Math.round(8 * d)));
        TextView capNote = body();
        capNote.setText("Blip stops after 30 minutes, or as soon as you open Messages or clear the notification.");
        c5.addView(capNote, MW(Math.round(8 * d)));
        page.addView(c5, MW(Math.round(16 * d)));

        Button test = outlineButton("Test blink (15s)");
        test.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!Settings.canDrawOverlays(MainActivity.this)) {
                    Toast.makeText(MainActivity.this, "Grant Display over other apps first",
                        Toast.LENGTH_LONG).show();
                    return;
                }
                BlipService.test(getApplicationContext(), 15);
                Toast.makeText(MainActivity.this, "Blinking for 15 seconds", Toast.LENGTH_SHORT).show();
            }
        });
        page.addView(test, MW(Math.round(24 * d), Math.round(48 * d)));
    }

    void markSwatches() {
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < swatches.length; i++) {
            GradientDrawable gd = (GradientDrawable) swatches[i].getBackground();
            if (i == selectedColorIndex) gd.setStroke(Math.round(3 * d), 0xFF1F1F1F);
            else gd.setStroke(0, 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String listeners = Settings.Secure.getString(getContentResolver(),
            "enabled_notification_listeners");
        boolean granted = listeners != null && listeners.contains(getPackageName());
        notifStatus.setText(granted ? "Granted" : "Not granted yet");
        notifStatus.setTextColor(granted ? 0xFF0B6B3A : 0xFF5F6368);
        boolean over = Settings.canDrawOverlays(this);
        overlayStatus.setText(over ? "Granted" : "Not granted yet");
        overlayStatus.setTextColor(over ? 0xFF0B6B3A : 0xFF5F6368);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        boolean fsi = nm.canUseFullScreenIntent();
        fullscreenStatus.setText(fsi ? "Granted" : "Not granted yet");
        fullscreenStatus.setTextColor(fsi ? 0xFF0B6B3A : 0xFF5F6368);
        boolean notifOk = nm.areNotificationsEnabled();
        notifEnabledStatus.setText(notifOk ? "Notifications allowed" : "All notifications blocked");
        notifEnabledStatus.setTextColor(notifOk ? 0xFF0B6B3A : 0xFFB3261E);
    }
}
