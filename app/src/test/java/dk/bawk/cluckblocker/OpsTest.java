package dk.bawk.cluckblocker;

import static org.junit.Assert.*;
import org.junit.Test;

public class OpsTest {
    @Test public void readsUidPackageAndTime() {
        Ops o = Ops.parse("Uid mode: RECORD_AUDIO: foreground\nRECORD_AUDIO: allow; time=+1d3h12m5s40ms ago; duration=+2s", "RECORD_AUDIO");
        assertEquals("foreground", o.uidMode);
        assertEquals("allow", o.pkgMode);
        assertEquals("1d 3h", Ops.brief(o.lastUsed));
        assertFalse(o.shut());
    }

    @Test public void uidModeWins() {
        assertFalse(Ops.parse("Uid mode: CAMERA: foreground\nCAMERA: ignore", "CAMERA").shut());
        assertTrue(Ops.parse("Uid mode: CAMERA: ignore\nCAMERA: allow", "CAMERA").shut());
        assertTrue(Ops.parse("CAMERA: ignore; rejectTime=+3m1s2ms ago", "CAMERA").shut());
    }

    @Test public void rejectionIsNotUse() {
        assertNull(Ops.parse("CAMERA: ignore; rejectTime=+3m1s2ms ago", "CAMERA").lastUsed);
        assertNull(Ops.parse("No operations.", "CAMERA").pkgMode);
    }

    @Test public void onlyRealPackageNames() {
        assertTrue(Ops.validPackage("com.example.lygte_2"));
        assertFalse(Ops.validPackage("com.example; reboot"));
        assertFalse(Ops.validPackage("--uid"));
    }

    @Test public void flashlightsHaveNoExcuse() {
        assertTrue(Suspect.noExcuse("Super Lommelygte"));
        assertFalse(Suspect.noExcuse("Signal org.thoughtcrime.securesms"));
    }
}
