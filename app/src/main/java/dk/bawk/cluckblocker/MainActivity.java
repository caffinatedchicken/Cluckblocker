package dk.bawk.cluckblocker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout list;
    private TextView summary, power;
    private Button connect, openAll;
    private IBeak beak;
    private boolean bound;

    private final Shizuku.OnBinderReceivedListener alive = () -> runOnUiThread(this::refresh);
    private final Shizuku.OnBinderDeadListener dead = () -> runOnUiThread(() -> { beak = null; bound = false; refresh(); });
    private final Shizuku.OnRequestPermissionResultListener answer = (code, result) -> runOnUiThread(this::refresh);
    private final ServiceConnection link = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName n, IBinder b) {
            beak = b != null && b.pingBinder() ? IBeak.Stub.asInterface(b) : null;
            refresh();
        }
        @Override public void onServiceDisconnected(ComponentName n) { beak = null; bound = false; refresh(); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, pad, pad, pad);
        ImageView hen = new ImageView(this);
        hen.setImageResource(R.drawable.ic_cluck);
        box.addView(hen, new LinearLayout.LayoutParams(-1, pad * 5));
        TextView title = text(box, getString(R.string.app_name), 28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        summary = text(box, "", 18);
        power = text(box, "", 14);
        connect = button(box, R.string.connect);
        connect.setOnClickListener(v -> connect());
        openAll = button(box, R.string.open_all);
        openAll.setOnClickListener(v -> openAll());
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        box.addView(list);
        text(box, getString(R.string.privacy), 14);
        Updater.addTo(this, box);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
        Shizuku.addBinderReceivedListenerSticky(alive);
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addRequestPermissionResultListener(answer);
    }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(alive);
        Shizuku.removeBinderDeadListener(dead);
        Shizuku.removeRequestPermissionResultListener(answer);
        if (bound) try { Shizuku.unbindUserService(args(), link, true); } catch (RuntimeException ignored) { }
        worker.shutdown();
        super.onDestroy();
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private TextView text(LinearLayout box, String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setPadding(0, 14, 0, 14);
        box.addView(t);
        return t;
    }

    private Button button(LinearLayout box, int label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        box.addView(b);
        return b;
    }

    // --- Shizuku

    private static boolean running() { try { return Shizuku.pingBinder() && !Shizuku.isPreV11(); } catch (RuntimeException e) { return false; } }

    private static boolean allowed() {
        try { return running() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; } catch (RuntimeException e) { return false; }
    }

    private Shizuku.UserServiceArgs args() {
        long v;
        try { v = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (PackageManager.NameNotFoundException e) { v = 1; }
        return new Shizuku.UserServiceArgs(new ComponentName(getPackageName(), Beak.class.getName()))
                .daemon(false).processNameSuffix("beak").tag("beak").version((int) v);
    }

    private void connect() {
        if (!running()) {
            new AlertDialog.Builder(this).setTitle(R.string.shizuku_title).setMessage(R.string.shizuku_help)
                    .setPositiveButton(android.R.string.ok, null).show();
            return;
        }
        if (!allowed()) try { Shizuku.requestPermission(1); } catch (RuntimeException e) { toast(e.getMessage()); }
        refresh();
    }

    // --- The list

    private SharedPreferences shut() { return getSharedPreferences("shut", MODE_PRIVATE); }

    private static String key(String pkg, boolean camera) { return pkg + (camera ? "|cam" : "|mic"); }

    private void refresh() {
        if (isDestroyed()) return;
        if (allowed() && !bound) {
            bound = true;
            try { Shizuku.bindUserService(args(), link); } catch (RuntimeException e) { bound = false; }
        }
        power.setText(beak != null ? R.string.power_on : allowed() ? R.string.power_wait : running() ? R.string.power_ask : R.string.power_off);
        connect.setVisibility(allowed() ? Button.GONE : Button.VISIBLE);
        openAll.setVisibility(shut().getAll().isEmpty() ? Button.GONE : Button.VISIBLE);
        openAll.setEnabled(beak != null);
        worker.execute(() -> {
            List<Suspect> all = Suspect.all(this);
            runOnUiThread(() -> show(all));
        });
    }

    private void show(List<Suspect> all) {
        if (isDestroyed()) return;
        list.removeAllViews();
        int mic = 0, cam = 0;
        Boolean system = null;
        for (Suspect s : all) {
            if (s.mic == Suspect.GRANTED) mic++;
            if (s.cam == Suspect.GRANTED) cam++;
            if (system == null || system != s.untouchable) {
                system = s.untouchable;
                text(list, getString(system ? R.string.head_system : R.string.head_yours), 20).setTypeface(Typeface.DEFAULT_BOLD);
            }
            TextView row = text(list, (s.fishy() ? "🐔 " : "") + s.name + "\n" + state(s, false) + "   " + state(s, true)
                    + (s.fishy() ? "\n" + getString(R.string.fishy) : ""), 16);
            row.setPadding(0, 28, 0, 28);
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> inspect(s));
        }
        summary.setText(getString(R.string.summary, mic, cam));
    }

    private String state(Suspect s, boolean camera) {
        int st = camera ? s.cam : s.mic;
        String what = getString(camera ? R.string.cam : R.string.mic) + " ";
        if (shut().contains(key(s.pkg, camera))) return what + "🔒";
        return what + (st == Suspect.GRANTED ? "✅" : st == Suspect.DENIED ? "🚫" : "–");
    }

    /** Asks the shell when the app last used each sensor, then offers to shut or open it. */
    private void inspect(Suspect s) {
        IBeak b = beak;
        if (b == null) { details(s, ""); return; }
        worker.execute(() -> {
            StringBuilder t = new StringBuilder();
            for (boolean camera : new boolean[] {false, true}) {
                if ((camera ? s.cam : s.mic) == Suspect.NEVER_ASKED) continue;
                String name = getString(camera ? R.string.cam : R.string.mic);
                try {
                    Ops o = Ops.parse(b.look(s.pkg, camera), camera ? "CAMERA" : "RECORD_AUDIO");
                    t.append(o.lastUsed == null ? getString(R.string.never_used, name) : getString(R.string.last_used, name, Ops.brief(o.lastUsed)));
                } catch (RemoteException | RuntimeException e) {
                    t.append(name).append(": ").append(e.getMessage());
                }
                t.append('\n');
            }
            runOnUiThread(() -> details(s, t.toString()));
        });
    }

    private void details(Suspect s, String gossip) {
        if (isFinishing() || isDestroyed()) return;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(50, 20, 50, 0);
        text(box, gossip + (s.untouchable ? getString(R.string.untouchable) : beak == null ? getString(R.string.no_power) : ""), 16);
        AlertDialog d = new AlertDialog.Builder(this).setTitle(s.name).setView(box)
                .setNeutralButton(R.string.app_settings, (x, w) -> startActivity(new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", s.pkg, null))))
                .setPositiveButton(android.R.string.ok, null).create();
        for (boolean camera : new boolean[] {false, true}) {
            boolean closed = shut().contains(key(s.pkg, camera));
            if (beak == null || s.untouchable && !closed || !closed && (camera ? s.cam : s.mic) != Suspect.GRANTED) continue;
            Button b = button(box, closed ? camera ? R.string.open_cam : R.string.open_mic : camera ? R.string.shut_cam : R.string.shut_mic);
            b.setOnClickListener(v -> { d.dismiss(); turn(s.pkg, s.name, camera, !closed); });
        }
        d.show();
    }

    private void turn(String pkg, String name, boolean camera, boolean close) {
        IBeak b = beak;
        if (b == null) { toast(getString(R.string.no_power)); return; }
        worker.execute(() -> {
            String msg;
            try {
                if (close) {
                    String token = b.shut(pkg, camera);
                    shut().edit().putString(key(pkg, camera), token).commit();
                    msg = getString(token.equals("pm") ? R.string.shut_by_permission : R.string.shut_silently, name);
                } else {
                    b.open(pkg, camera, shut().getString(key(pkg, camera), "pm"));
                    shut().edit().remove(key(pkg, camera)).commit();
                    msg = getString(R.string.opened, name);
                }
            } catch (RemoteException | RuntimeException e) {
                msg = getString(R.string.failed, e.getMessage());
            }
            String m = msg;
            runOnUiThread(() -> { toast(m); refresh(); });
        });
    }

    private void openAll() {
        for (Map.Entry<String, ?> e : shut().getAll().entrySet()) {
            String pkg = e.getKey().substring(0, e.getKey().length() - 4);
            try {
                getPackageManager().getPackageInfo(pkg, 0);
                turn(pkg, pkg, e.getKey().endsWith("|cam"), false);
            } catch (PackageManager.NameNotFoundException gone) {
                shut().edit().remove(e.getKey()).apply();
            }
        }
        refresh();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
}
