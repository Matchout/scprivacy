package com.miui.scprivacy;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class PolicyTest {
    void h1(String value) {}
    void h1(int value) {}
    void c1(String value) {}
    int j1(String value) { return 0; }

    public static void main(String[] args) throws Exception {
        assert !Policy.blocked(null);
        assert Policy.blocked(new URL("https://flash.sec.miui.com/user/ra?test=1"));
        assert Policy.blocked(new URL("https://data.sec.miui.com/data/upload/part"));
        assert !Policy.blocked(new URL("https://flash.sec.miui.com/user/rating"));
        assert !Policy.blocked(new URL("https://data.sec.miui.com/data/uploadStatus"));
        assert !Policy.blocked(new URL("https://data.sec.miui.com.example.org/data/upload"));
        assert !Policy.blocked(new URL("https://api.sec.miui.com/earthquake/volunteer"));
        assert Policy.blocked(new URL("https://api.sec.miui.com/earthquake/volunteer/a"));

        var methods = PolicyTest.class.getDeclaredMethods();
        assert Policy.uniqueWrite(methods, "h1") == null;
        assert Policy.uniqueWrite(methods, "c1") != null;
        assert Policy.uniqueWrite(methods, "j1") == null;
        assert Policy.uniqueWrite(methods, "missing") == null;

        var status = new Policy.Status();
        assert status.degraded();
        status.attempt(() -> {});
        assert !status.degraded();
        status.attempt(() -> { throw new IllegalStateException("sensitive"); });
        status.attempt(() -> { throw new NoClassDefFoundError(); });
        status.attempt(() -> {});
        assert status.installed == 2 && status.failed == 2 && status.degraded();
        assert !status.toString().contains("sensitive");
        var partial = new Policy.Status();
        partial.attempt(() -> {});
        partial.skipped++;
        assert partial.degraded();

        Path apk = Files.createTempFile("manifest", ".zip");
        String sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        try {
            assert !Policy.known(apk.toString(), sha);
            try (var out = new ZipOutputStream(Files.newOutputStream(apk))) {
                out.putNextEntry(new ZipEntry("AndroidManifest.xml"));
                out.write(new byte[]{97,98,99});
            }
            assert Policy.known(apk.toString(), sha);
            assert !Policy.known(apk.toString(), "");
            assert !Policy.known(apk.toString(), "0".repeat(64));
        } finally {
            Files.deleteIfExists(apk);
        }
        System.out.println("Policy tests passed");
    }
}
