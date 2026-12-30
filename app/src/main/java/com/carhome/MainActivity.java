package com.carhome;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.*;
import android.media.session.MediaController;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private TextView carName, song, artist;
    private ImageView carPhoto;
    private Button playButton;

    private final Runnable refresh = new Runnable() {
        public void run() { updateMusic(); handler.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("car", MODE_PRIVATE);
        buildHome();
        showWelcome();
    }

    @Override protected void onResume() { super.onResume(); handler.post(refresh); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(refresh); }
    @Override public void onBackPressed() { }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable card(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(16));
        return d;
    }

    private LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        return t;
    }

    private Button button(String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setBackground(card(0xFF2A3050));
        b.setOnClickListener(action);
        return b;
    }

    private LinearLayout.LayoutParams size(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(dp(5), dp(5), dp(5), dp(5));
        return p;
    }

    private void buildHome() {
        LinearLayout root = box(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(0xFF0D1020);
        root.setPadding(dp(6), dp(6), dp(6), dp(6));

        LinearLayout rail = box(LinearLayout.VERTICAL);
        rail.addView(button("Apps", v -> showApps()), size(-1, 0, 1));
        rail.addView(button("Phone", v -> open(new Intent(Intent.ACTION_DIAL))), size(-1, 0, 1));
        rail.addView(button("Setup", v -> showSetup()), size(-1, 0, 1));
        root.addView(rail, new LinearLayout.LayoutParams(dp(96), -1));

        LinearLayout center = box(LinearLayout.VERTICAL);
        center.setBackground(card(0xFF171B30));
        carName = text(prefs.getString("car", "MY CAR"), 26);
        center.addView(carName, size(-1, -2, 0));
        carPhoto = new ImageView(this);
        center.addView(carPhoto, size(-1, 0, 1));
        loadPhoto();
        TextClock clock = new TextClock(this);
        clock.setFormat12Hour("h:mm a  •  EEE, d MMM");
        clock.setFormat24Hour("HH:mm  •  EEE, d MMM");
        clock.setTextColor(Color.WHITE);
        clock.setTextSize(20);
        clock.setGravity(Gravity.CENTER);
        center.addView(clock, size(-1, -2, 0));
        root.addView(center, size(0, -1, 2));

        LinearLayout side = box(LinearLayout.VERTICAL);
        side.addView(button("Open Maps", v -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))), size(-1, 0, 1));
        LinearLayout music = box(LinearLayout.VERTICAL);
        music.setBackground(card(0xFF171B30));
        music.setGravity(Gravity.CENTER);
        song = text("Nothing playing", 18);
        artist = text("", 14);
        music.addView(song);
        music.addView(artist);
        LinearLayout controls = box(LinearLayout.HORIZONTAL);
        controls.addView(button("⏮", v -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)), size(0, dp(56), 1));
        playButton = button("⏯", v -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        controls.addView(playButton, size(0, dp(56), 1));
        controls.addView(button("⏭", v -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)), size(0, dp(56), 1));
        music.addView(controls);
        side.addView(music, size(-1, 0, 1.4f));
        root.addView(side, size(0, -1, 1));
        setContentView(root);
    }

    private void showWelcome() {
        Dialog d = new Dialog(this, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        TextView t = text("Welcome back, " + prefs.getString("name", "driver"), 34);
        t.setBackgroundColor(0xFF0D1020);
        t.setAlpha(0f);
        d.setContentView(t);
        d.show();
        t.animate().alpha(1f).setDuration(900);
        handler.postDelayed(() -> { if (!isDestroyed()) d.dismiss(); }, 2200);
    }

    private void open(Intent i) {
        try { startActivity(i); }
        catch (Exception e) { Toast.makeText(this, "No app found for this", Toast.LENGTH_SHORT).show(); }
    }

    private void showApps() {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = getPackageManager().queryIntentActivities(main, 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(getPackageManager()));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("Apps").setItems(names, (d, i) -> {
            String pkg = apps.get(i).activityInfo.packageName;
            String cls = apps.get(i).activityInfo.name;
            open(new Intent(main).setClassName(pkg, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }).show();
    }

    private void showSetup() {
        LinearLayout form = box(LinearLayout.VERTICAL);
        EditText name = new EditText(this);
        name.setHint("Your name");
        name.setText(prefs.getString("name", ""));
        EditText car = new EditText(this);
        car.setHint("Car name");
        car.setText(prefs.getString("car", ""));
        form.addView(name);
        form.addView(car);
        form.addView(button("Choose car photo", v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
            try { startActivityForResult(pick, 1); }
            catch (Exception e) { Toast.makeText(this, "No file picker found", Toast.LENGTH_SHORT).show(); }
        }));
        form.addView(button("Allow song details", v ->
            open(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));
        new AlertDialog.Builder(this).setTitle("Setup").setView(form).setPositiveButton("Save", (d, w) -> {
            String n = name.getText().toString().trim();
            String c = car.getText().toString().trim();
            prefs.edit().putString("name", n.isEmpty() ? "driver" : n)
                 .putString("car", c.isEmpty() ? "MY CAR" : c).apply();
            carName.setText(prefs.getString("car", "MY CAR"));
        }).show();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != 1 || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        prefs.edit().putString("photo", uri.toString()).apply();
        loadPhoto();
    }

    private void loadPhoto() {
        String saved = prefs.getString("photo", null);
        if (saved == null) return;
        try (java.io.InputStream in = getContentResolver().openInputStream(Uri.parse(saved))) {
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inSampleSize = 2;
            carPhoto.setImageBitmap(android.graphics.BitmapFactory.decodeStream(in, null, o));
        } catch (Exception e) { prefs.edit().remove("photo").apply(); }
    }

    private MediaController controller() {
        try {
            MediaSessionManager m = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> list = m.getActiveSessions(new ComponentName(this, MediaListener.class));
            return list.isEmpty() ? null : list.get(0);
        } catch (SecurityException e) { return null; }
    }

    private void updateMusic() {
        MediaController c = controller();
        MediaMetadata data = c == null ? null : c.getMetadata();
        String title = data == null ? null : data.getString(MediaMetadata.METADATA_KEY_TITLE);
        String by = data == null ? null : data.getString(MediaMetadata.METADATA_KEY_ARTIST);
        song.setText(title == null ? "Nothing playing" : title);
        artist.setText(by == null ? "" : by);
        PlaybackState s = c == null ? null : c.getPlaybackState();
        playButton.setText(s != null && s.getState() == PlaybackState.STATE_PLAYING ? "⏸" : "▶");
    }

    private void mediaKey(int code) {
        KeyEvent down = new KeyEvent(KeyEvent.ACTION_DOWN, code);
        KeyEvent up = new KeyEvent(KeyEvent.ACTION_UP, code);
        MediaController c = controller();
        if (c != null) {
            c.dispatchMediaButtonEvent(down);
            c.dispatchMediaButtonEvent(up);
        } else {
            AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE);
            a.dispatchMediaKeyEvent(down);
            a.dispatchMediaKeyEvent(up);
        }
    }
}
