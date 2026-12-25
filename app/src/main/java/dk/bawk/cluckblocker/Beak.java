package dk.bawk.cluckblocker;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Runs in a separate process with shell rights, started by Shizuku. */
public final class Beak extends IBeak.Stub {
    public Beak() {}

    @Override public void destroy() { System.exit(0); }

    private static String op(boolean camera) { return camera ? "CAMERA" : "RECORD_AUDIO"; }

    @Override public String look(String pkg, boolean camera) {
        check(pkg);
        return run("appops", "get", pkg, op(camera));
    }

    /**
     * First choice: appops "ignore". The app keeps its permission but gets silence or a black picture.
     * Some Android versions quietly refuse that, so it is read back; if it did not stick, the permission itself is taken.
     */
    @Override public String shut(String pkg, boolean camera) {
        check(pkg);
        String op = op(camera);
        Ops before = Ops.parse(look(pkg, camera), op);
        try {
            run("appops", "set", "--uid", pkg, op, "ignore");
            run("appops", "set", pkg, op, "ignore");
            if (Ops.parse(look(pkg, camera), op).shut()) return "ops " + or(before.uidMode) + " " + or(before.pkgMode);
        } catch (IllegalStateException refused) {
            // Fall through to the permission.
        }
        quietly("appops", "set", "--uid", pkg, op, or(before.uidMode));
        quietly("appops", "set", pkg, op, or(before.pkgMode));
        run("pm", "revoke", pkg, "android.permission." + op);
        return "pm";
    }

    @Override public void open(String pkg, boolean camera, String token) {
        check(pkg);
        String op = op(camera);
        String[] t = token.split(" ");
        if (t[0].equals("pm")) {
            run("pm", "grant", pkg, "android.permission." + op);
        } else if (t[0].equals("ops") && t.length == 3 && Ops.validMode(t[1]) && Ops.validMode(t[2])) {
            run("appops", "set", "--uid", pkg, op, t[1]);
            run("appops", "set", pkg, op, t[2]);
        } else throw new IllegalArgumentException("token");
    }

    private static String or(String mode) { return mode != null && Ops.validMode(mode) ? mode : "default"; }

    private static void check(String pkg) { if (!Ops.validPackage(pkg)) throw new IllegalArgumentException("package"); }

    private static void quietly(String... cmd) { try { run(cmd); } catch (IllegalStateException ignored) { } }

    private static String run(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            p.getOutputStream().close();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = p.getInputStream()) {
                byte[] b = new byte[4096];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            }
            if (!p.waitFor(10, TimeUnit.SECONDS)) { p.destroy(); throw new IllegalStateException("timeout"); }
            String s = out.toString("UTF-8").trim();
            if (p.exitValue() != 0 || s.startsWith("Error") || s.contains("Exception"))
                throw new IllegalStateException(s.isEmpty() ? "exit " + p.exitValue() : s.split("\n")[0]);
            return s;
        } catch (IOException e) {
            throw new IllegalStateException(e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted");
        }
    }
}
