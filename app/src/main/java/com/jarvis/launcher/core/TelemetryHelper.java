package com.jarvis.launcher.core;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;

import java.util.Locale;

public class TelemetryHelper {
    public static class Snapshot {
        public int batteryPct;
        public boolean charging;
        public float batteryTempC;
        public int batteryVoltMv;
        public int ramUsedPct;
        public float ramUsedGb;
        public float ramTotalGb;
        public int storageUsedPct;
        public float storageFreeGb;
        public float storageTotalGb;
        public String netLabel;
        public String uptime;
        public int cores;
        public String deviceModel;
        public String androidVer;
    }

    public static Snapshot capture(Context ctx) {
        Snapshot s = new Snapshot();

        // Battery
        try {
            Intent b = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int level = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                s.batteryPct = scale > 0 ? Math.round((level * 100f) / scale) : 0;
                int status = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                s.charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
                s.batteryTempC = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
                s.batteryVoltMv = b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            }
        } catch (Exception ignored) {}

        // RAM
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                float total = mi.totalMem / (1024f * 1024f * 1024f);
                float avail = mi.availMem / (1024f * 1024f * 1024f);
                s.ramTotalGb = total;
                s.ramUsedGb = Math.max(0f, total - avail);
                s.ramUsedPct = total > 0 ? Math.round((s.ramUsedGb / total) * 100f) : 0;
            }
        } catch (Exception ignored) {}

        // Storage
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long total = stat.getTotalBytes();
            long avail = stat.getAvailableBytes();
            s.storageTotalGb = total / (1024f * 1024f * 1024f);
            s.storageFreeGb = avail / (1024f * 1024f * 1024f);
            s.storageUsedPct = total > 0 ? Math.round(((total - avail) * 100f) / total) : 0;
        } catch (Exception ignored) {}

        // Network
        s.netLabel = "OFFLINE";
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                Network net = cm.getActiveNetwork();
                NetworkCapabilities nc = net != null ? cm.getNetworkCapabilities(net) : null;
                if (nc != null) {
                    if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                        if (wm != null) {
                            WifiInfo wi = wm.getConnectionInfo();
                            int speed = wi != null ? wi.getLinkSpeed() : -1;
                            s.netLabel = speed > 0 ? ("WIFI " + speed + "M") : "WIFI";
                        } else {
                            s.netLabel = "WIFI";
                        }
                    } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        s.netLabel = "CELLULAR";
                    } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                        s.netLabel = "ETH";
                    } else {
                        s.netLabel = "ONLINE";
                    }
                }
            }
        } catch (Exception ignored) {}

        // System
        long secs = SystemClock.elapsedRealtime() / 1000L;
        long hrs = secs / 3600L;
        long mins = (secs % 3600L) / 60L;
        s.uptime = String.format(Locale.US, "%dh %02dm", hrs, mins);
        s.cores = Runtime.getRuntime().availableProcessors();
        s.deviceModel = Build.MODEL != null ? Build.MODEL.toUpperCase(Locale.US) : "ANDROID";
        s.androidVer = "AND " + Build.VERSION.RELEASE;
        return s;
    }
}
