package com.miui.scprivacy;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

final class Policy {
    private static final String[][] RULES = {
        {"flash.sec.miui.com", "/user/ra"},
        {"flash.sec.miui.com", "/user/cat"},
        {"flash.sec.miui.com", "/gc/dir"},
        {"flash.sec.miui.com", "/game/union"},
        {"api.sec.miui.com", "/earthquake/volunteer/"},
        {"data.sec.miui.com", "/data/upload"},
        {"api.sec.miui.com", "/data/check"},
    };

    static boolean blocked(URL url) {
        if (url == null || url.getPath() == null) return false;
        String path = url.getPath();
        for (String[] rule : RULES) {
            if (!rule[0].equalsIgnoreCase(url.getHost())) continue;
            String prefix = rule[1];
            if (path.equals(prefix) || path.startsWith(prefix.endsWith("/") ? prefix : prefix + "/"))
                return true;
        }
        return false;
    }

    // Compatibility hint only. A manifest digest does not authenticate an APK.
    static boolean known(String apk, String approved) {
        if (apk == null || approved == null || approved.isEmpty()) return false;
        try (ZipFile zip = new ZipFile(apk)) {
            ZipEntry entry = zip.getEntry("AndroidManifest.xml");
            if (entry == null || entry.getSize() <= 0 || entry.getSize() > 2097152) return false;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = zip.getInputStream(entry)) {
                byte[] buf = new byte[8192];
                int total = 0;
                for (int n; (n = in.read(buf)) != -1;) {
                    if ((total += n) > 2097152) return false;
                    digest.update(buf, 0, n);
                }
                if (total != entry.getSize()) return false;
            }
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(Integer.toHexString(256 + (b & 255)), 1, 3);
            for (String value : approved.split(",")) {
                if (value.equalsIgnoreCase(hex.toString())) return true;
            }
        } catch (Exception ignored) {
            // Never include device paths or exception messages in release logs.
        }
        return false;
    }

    interface Action { void run() throws Exception; }

    static final class Status {
        int installed, failed, skipped;
        void attempt(Action action) {
            try {
                action.run();
                installed++;
            } catch (Exception | LinkageError failure) {
                failed++;
            }
        }
        boolean degraded() { return failed > 0 || skipped > 0 || installed == 0; }
        @Override public String toString() {
            return installed + " failed=" + failed + " skipped=" + skipped;
        }
    }

    static boolean concreteVoid(Method m) {
        return m.getReturnType() == void.class && !Modifier.isAbstract(m.getModifiers())
                && !m.isSynthetic() && !m.isBridge();
    }

    static final Set<String> DB_METHODS = new HashSet<>(Arrays.asList(
            "h1", "f1", "c1", "j1", "n1", "l1", "a1", "Y0"));

    static Method uniqueWrite(Method[] methods, String name) {
        Method found = null;
        for (Method m : methods) {
            if (!name.equals(m.getName()) || !concreteVoid(m) || m.getParameterCount() != 1) continue;
            if (found != null) return null;
            found = m;
        }
        return found;
    }
}
