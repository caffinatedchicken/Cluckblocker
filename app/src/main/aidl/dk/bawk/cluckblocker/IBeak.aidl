package dk.bawk.cluckblocker;

/** The few things Cluckblocker may do with shell rights. Deliberately not a "run any command" door. */
interface IBeak {
    void destroy() = 16777114; // Called by Shizuku.
    String look(String pkg, boolean camera) = 1;
    /** Returns a token for open(), or throws IllegalStateException with the reason. */
    String shut(String pkg, boolean camera) = 2;
    void open(String pkg, boolean camera, String token) = 3;
}
