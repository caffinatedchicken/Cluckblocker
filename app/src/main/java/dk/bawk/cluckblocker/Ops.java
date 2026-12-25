package dk.bawk.cluckblocker;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads what "appops get" prints. Pure Java, so it can be tested. */
final class Ops {
    /** Null when the line is missing. */
    final String uidMode, pkgMode, lastUsed;

    private Ops(String uidMode, String pkgMode, String lastUsed) {
        this.uidMode = uidMode;
        this.pkgMode = pkgMode;
        this.lastUsed = lastUsed;
    }

    static Ops parse(String out, String op) {
        String uid = null, pkg = null, used = null;
        for (String raw : out.split("\n")) {
            String line = raw.trim();
            boolean isUid = line.startsWith("Uid mode: ");
            if (isUid) line = line.substring(10);
            if (!line.startsWith(op + ": ")) continue;
            String rest = line.substring(op.length() + 2);
            String mode = rest.split("[; ]")[0];
            if (isUid) { uid = mode; continue; }
            pkg = mode;
            Matcher m = Pattern.compile("(?:^|[; ])time=\\+?([0-9dhms]+)").matcher(rest);
            if (m.find()) used = m.group(1);
        }
        return new Ops(uid, pkg, used);
    }

    /** Android lets the uid mode win whenever there is one. */
    boolean shut() { return closed(uidMode != null ? uidMode : pkgMode); }

    private static boolean closed(String mode) { return "ignore".equals(mode) || "deny".equals(mode); }

    /** "1d3h12m5s40ms" becomes "1d3h": two units are plenty for gossip. */
    static String brief(String t) {
        Matcher m = Pattern.compile("\\d+(?:ms|[dhms])").matcher(t);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 2 && m.find(); i++) {
            if (m.group().endsWith("ms") && i > 0) break;
            b.append(i > 0 ? " " : "").append(m.group());
        }
        return b.toString();
    }

    static boolean validPackage(String p) { return p != null && p.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+"); }

    static boolean validMode(String m) { return m.matches("allow|ignore|deny|default|foreground"); }
}
