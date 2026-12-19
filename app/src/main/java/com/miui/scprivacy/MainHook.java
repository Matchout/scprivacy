package com.miui.scprivacy;

import android.util.Log;
import android.os.Message;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.Proxy;
import java.net.URL;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import com.miui.scprivacy.Policy.Status;

public class MainHook extends XposedModule {
    private static final String TAG = "SCPrivacy";
    private static final String TARGET = "com.miui.securitycenter";
    private static final Set<String> DB_PAYLOAD = new HashSet<>(Arrays.asList(
            "co.k", "co.j", "co.d", "co.m", "co.n", "co.f", "co.b", "co.a"));
    private final AtomicBoolean started = new AtomicBoolean();
    private String processName;

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        processName = param.getProcessName();
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (!TARGET.equals(param.getPackageName()) || processName == null
                || processName.contains("bootaware") || !started.compareAndSet(false, true)) return;
        ClassLoader cl = param.getClassLoader();
        Status url = new Status(), ot = new Status();
        url.attempt(() -> installUrl(URL.class.getDeclaredMethod("openConnection")));
        url.attempt(() -> installUrl(URL.class.getDeclaredMethod("openConnection", Proxy.class)));
        installAnalytics(cl, ot);
        boolean degraded = url.degraded() || ot.degraded();
        String summary = "url=" + url + " ot=" + ot;
        boolean remote = processName.endsWith(".remote");
        if (remote || TARGET.equals(processName)) {
            android.content.pm.ApplicationInfo info = param.getApplicationInfo();
            if (info == null || !Policy.known(info.sourceDir, BuildConfig.SC_MANIFESTS)) {
                degraded = true;
                summary += " internal=SKIPPED_UNKNOWN_VERSION";
            } else {
                Status db = new Status();
                installDb(cl, db);
                summary += " db=" + db;
                degraded |= db.degraded();
                if (remote) {
                    Status aidl = new Status(), dispatch = new Status();
                    aidl.attempt(() -> installAidl(cl));
                    dispatch.attempt(() -> installDispatch(cl));
                    summary += " aidl=" + aidl + " dispatch=" + dispatch;
                    degraded |= aidl.degraded() || dispatch.degraded();
                }
            }
        }
        log(degraded ? Log.WARN : Log.INFO, TAG,
                "installation " + summary + (degraded ? " DEGRADED" : ""));
    }

    private void installUrl(Method method) {
        hook(method).setExceptionMode(ExceptionMode.PASSTHROUGH).intercept(chain -> {
            if (Policy.blocked((URL) chain.getThisObject())) throw new IOException("Request blocked");
            return chain.proceed();
        });
    }

    private void installAnalytics(ClassLoader cl, Status status) {
        try {
            Class<?> type = Class.forName("com.xiaomi.onetrack.OneTrack", false, cl);
            for (Method method : type.getDeclaredMethods()) {
                String name = method.getName();
                if (!(name.startsWith("track") || name.equals("adTrack"))) continue;
                if (!Policy.concreteVoid(method)) continue;
                status.attempt(() -> suppress(method));
            }
        } catch (Exception | LinkageError unavailable) {
            status.failed++;
        }
    }

    private void suppress(Method method) {
        method.setAccessible(true);
        hook(method).intercept(chain -> null);
    }

    private void installDb(ClassLoader cl, Status status) {
        try {
            Method[] methods = Class.forName("eo.k", false, cl).getDeclaredMethods();
            for (String name : Policy.DB_METHODS) {
                Method method = Policy.uniqueWrite(methods, name);
                if (method == null) status.skipped++;
                else status.attempt(() -> suppress(method));
            }
        } catch (Exception | LinkageError unavailable) {
            status.failed++;
        }
    }

    private void installAidl(ClassLoader cl) throws ReflectiveOperationException {
        Class<?> impl = Class.forName(
                "com.xiaomi.security.xsof.MiSafetyDetectService$MiSafetyDetectImpl", false, cl);
        Method p = impl.getDeclaredMethod("p", int.class, String.class);
        if (p.getReturnType() != boolean.class || Modifier.isStatic(p.getModifiers())
                || Modifier.isAbstract(p.getModifiers())) throw new NoSuchMethodException();
        p.setAccessible(true);
        hook(p).intercept(chain -> {
            Object caller = chain.getArg(1);
            if (!(caller instanceof String) || TARGET.equals(caller)) return chain.proceed();
            return Boolean.FALSE;
        });
    }

    private void installDispatch(ClassLoader cl) throws ReflectiveOperationException {
        Method method = Class.forName("eo.k$b", false, cl).getDeclaredMethod("dispatchMessage", Message.class);
        if (!Policy.concreteVoid(method) || Modifier.isStatic(method.getModifiers()))
            throw new NoSuchMethodException();
        method.setAccessible(true);
        hook(method).intercept(chain -> {
            Message msg = (Message) chain.getArg(0);
            Object obj = msg == null ? null : msg.obj;
            if (obj != null && DB_PAYLOAD.contains(obj.getClass().getName())) return null;
            return chain.proceed();
        });
    }
}
