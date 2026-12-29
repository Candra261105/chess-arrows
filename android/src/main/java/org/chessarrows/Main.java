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
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
        guide.setText("\nSolo practice only · Never use against people.\n\nAllow display over apps, return here and share the entire screen. Open your 2D practice board.\n\nStart Auto checks the full screen up to 10 times until a board is found. Manual waits for Scan. Both modes find the board for you.\n\nCheck Bottom and Turn. Tap Scan for the next position. Use Frame only if detection fails. Drag the grip to move the toolbar.\n\nScreen images may include private content. Processing stays in memory on this device. Stop sharing when finished.\n");
        page.addView(guide);
        Button start = new Button(this);
        start.setText("Start Auto");
        start.setBackgroundColor(0xffadf27b);
        start.setTextColor(Color.BLACK);
        Button manual = new Button(this);
        manual.setText("Manual · scan on tap");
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
            startActivityForResult(share, v==start?43:42);
        };
        start.setOnClickListener(launch);
        manual.setOnClickListener(launch);
        page.addView(start);
        page.addView(manual);
        Button stop = new Button(this);
        stop.setText("Stop sharing");
        stop.setOnClickListener(v -> stopService(new Intent(this, Overlay.class)));
        page.addView(stop);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        if ((code == 42 || code == 43) && result == RESULT_OK && data != null) {
            startForegroundService(new Intent(this, Overlay.class).putExtra("grant", data).putExtra("auto",code==43));
            moveTaskToBack(true);
        }
    }
}
