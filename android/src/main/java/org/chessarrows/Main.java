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
        guide.setText("\nPractice only · Never use against people.\n\n1   Allow display over apps, return here and press Start. Share the entire screen so the coordinates match.\n\n2   Open a 2D practice board. Tap Frame, then touch the top left and bottom right corners of the board.\n\n3   Set the bottom color and the player to move. Tap Scan after each move. Drag the grip to move the toolbar.\n\nOnly Scan requests an image. It may include private content. Processing stays in memory on this device. Stop sharing when finished. Reframe if the board moves.\n");
        page.addView(guide);
        Button start = new Button(this);
        start.setText("Start practice");
        start.setBackgroundColor(0xffadf27b);
        start.setTextColor(Color.BLACK);
        start.setOnClickListener(v -> {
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
        });
        page.addView(start);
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
        if (code == 42 && result == RESULT_OK && data != null) {
            startForegroundService(new Intent(this, Overlay.class).putExtra("grant", data));
        }
    }
}
