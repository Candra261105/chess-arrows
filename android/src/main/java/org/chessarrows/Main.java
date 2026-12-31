package org.chessarrows;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.projection.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Main extends Activity {
    private SharedPreferences prefs;
    private Switch setting(String key, String text, boolean initial) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextColor(Color.WHITE);
        s.setTextSize(16);
        s.setMinHeight((int)(54 * getResources().getDisplayMetrics().density));
        s.setChecked(prefs.getBoolean(key, initial));
        s.setOnCheckedChangeListener((v,on) -> prefs.edit().putBoolean(key,on).apply());
        return s;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("practice", MODE_PRIVATE);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad*2, pad, pad*2);
        page.setBackgroundColor(0xff12171b);
        TextView title = new TextView(this);
        title.setText("Chess Arrows");
        title.setTextSize(32);
        title.setTextColor(0xffadf27b);
        page.addView(title);
        TextView guide = new TextView(this);
        guide.setTextSize(17);
        guide.setTextColor(Color.WHITE);
        guide.setText("\nSolo practice only. Never use against people.\n\nSet up your next session. Leave both color switches off for White.\n");
        page.addView(guide);
        page.addView(setting("bottom","Black at the bottom",false));
        page.addView(setting("turn","Black moves first in this position",false));
        page.addView(setting("auto","Find board on start",false));
        TextView privacy = new TextView(this);
        privacy.setTextColor(0xffcbd3d5);
        privacy.setTextSize(15);
        privacy.setText("\nShare the entire screen, then open your practice board. Auto checks up to 10 frames. With Auto off, tap Scan to begin.\n\nFrames can include private content. Analysis stays on this device. Stop sharing before opening other apps.\n");
        page.addView(privacy);
        Button start = new Button(this);
        start.setText("Start practice overlay");
        start.setBackgroundColor(0xffadf27b);
        start.setTextColor(Color.BLACK);
        View.OnClickListener launch = v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
                return;
            }
            stopService(new Intent(this, Overlay.class));
            MediaProjectionManager manager = getSystemService(MediaProjectionManager.class);
            Intent share = Build.VERSION.SDK_INT >= 34
                ? manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
                : manager.createScreenCaptureIntent();
            startActivityForResult(share, 42);
        };
        start.setOnClickListener(launch);
        page.addView(start);
        Button stop = new Button(this);
        stop.setText("Stop sharing");
        stop.setOnClickListener(v -> stopService(new Intent(this, Overlay.class)));
        page.addView(stop);
        TextView help = new TextView(this);
        help.setTextColor(0xffcbd3d5);
        help.setText("\nScan refreshes the same turn. Turn switches sides and scans. Tap the status for Frame or Clear. Drag it to move the panel.");
        page.addView(help);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if (code == 42 && result == RESULT_OK && data != null) {
            startForegroundService(new Intent(this, Overlay.class).putExtra("grant", data)
                .putExtra("auto",prefs.getBoolean("auto",false))
                .putExtra("bottom",prefs.getBoolean("bottom",false))
                .putExtra("turn",prefs.getBoolean("turn",false)));
            moveTaskToBack(true);
        }
    }
}
