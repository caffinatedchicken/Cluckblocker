package dk.bawk.cluckblocker;

import android.Manifest;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.telecom.TelecomManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** An app that has asked for the microphone or the camera. */
final class Suspect {
    static final int NEVER_ASKED = 0, DENIED = 1, GRANTED = 2;
    String pkg, name;
    int mic, cam;
    /** Part of the phone, or the one that makes emergency calls: may be looked at, never touched. */
    boolean untouchable;

    boolean fishy() { return mic == GRANTED && noExcuse(name + " " + pkg); }

    /** Things that have no business listening. */
    static boolean noExcuse(String s) {
        String l = s.toLowerCase(Locale.ROOT);
        for (String w : new String[] {"lygte", "flashlight", "torch", "calculator", "lommeregner", "wallpaper", "baggrundsbillede",
                "weather", "vejr", "compass", "kompas", "solitaire", "kabale", "qr", "alarm clock", "vækkeur"})
            if (l.contains(w)) return true;
        return false;
    }

    static List<Suspect> all(Context c) {
        PackageManager pm = c.getPackageManager();
        TelecomManager tm = c.getSystemService(TelecomManager.class);
        String dialer = tm == null ? null : tm.getDefaultDialerPackage();
        List<Suspect> out = new ArrayList<>();
        for (PackageInfo p : pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)) {
            Suspect s = new Suspect();
            s.pkg = p.packageName;
            s.mic = state(p, Manifest.permission.RECORD_AUDIO);
            s.cam = state(p, Manifest.permission.CAMERA);
            if (s.mic == NEVER_ASKED && s.cam == NEVER_ASKED || p.applicationInfo == null) continue;
            s.name = p.applicationInfo.loadLabel(pm).toString();
            s.untouchable = (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0
                    || p.applicationInfo.uid < 10_000 || s.pkg.equals(dialer) || s.pkg.equals(c.getPackageName());
            out.add(s);
        }
        out.sort((a, b) -> a.rank() != b.rank() ? b.rank() - a.rank() : a.name.compareToIgnoreCase(b.name));
        return out;
    }

    private int rank() { return (fishy() ? 8 : 0) + (untouchable ? 0 : 4) + (mic == GRANTED ? 2 : 0) + (cam == GRANTED ? 1 : 0); }

    private static int state(PackageInfo p, String permission) {
        if (p.requestedPermissions == null) return NEVER_ASKED;
        for (int i = 0; i < p.requestedPermissions.length; i++)
            if (permission.equals(p.requestedPermissions[i]))
                return (p.requestedPermissionsFlags[i] & PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0 ? GRANTED : DENIED;
        return NEVER_ASKED;
    }
}
