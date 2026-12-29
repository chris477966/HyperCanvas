package io.github.chris477966.hypercanvas.aod;

import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class Bridge extends SystemUiBridge {
    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lp) {
        if ("io.github.chris477966.hypercanvas.testbed".equals(lp.packageName)
                && lp.packageName.equals(lp.processName)) {
            SleepTransition.install(lp.classLoader);
            return;
        }
        super.handleLoadPackage(lp);
    }
}
