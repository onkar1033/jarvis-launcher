package com.jarvis.launcher.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.provider.Settings;
import android.speech.RecognizerIntent;

import java.lang.reflect.Method;
import java.util.Locale;

public class SystemActions {
    private static boolean torchOn = false;

    public static boolean isTorchOn() {
        return torchOn;
    }

    public static boolean toggleTorch(Context ctx) {
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return false;
            String camId = null;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer lens = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && lens != null && lens == CameraCharacteristics.LENS_FACING_BACK) {
                    camId = id;
                    break;
                }
            }
            if (camId == null && cm.getCameraIdList().length > 0) camId = cm.getCameraIdList()[0];
            if (camId != null) {
                torchOn = !torchOn;
                cm.setTorchMode(camId, torchOn);
                return true;
            }
        } catch (Exception ignored) {
            torchOn = false;
        }
        return false;
    }

    public static void expandNotifications(Context ctx) {
        try {
            Object sb = ctx.getSystemService("statusbar");
            if (sb != null) {
                Class<?> cls = Class.forName("android.app.StatusBarManager");
                Method m = cls.getMethod("expandNotificationsPanel");
                m.invoke(sb);
            }
        } catch (Exception ignored) {}
    }

    public static void openSettings(Context ctx, String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            try {
                Intent fallback = new Intent(Settings.ACTION_SETTINGS);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(fallback);
            } catch (Exception ignored) {}
        }
    }

    public static void openCamera(Context ctx) {
        try {
            Intent i = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void openDialer(Context ctx) {
        try {
            Intent i = new Intent(Intent.ACTION_DIAL);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void openAppInfo(Context ctx, String pkg) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void uninstallApp(Context ctx, String pkg) {
        try {
            Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void dialNumber(Context ctx, String number) {
        try {
            Intent i = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void navigateTo(Context ctx, String place) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            webSearch(ctx, "directions to " + place);
        }
    }

    public static boolean startTimer(Context ctx, int seconds, String label) {
        try {
            Intent i = new Intent(android.provider.AlarmClock.ACTION_SET_TIMER);
            i.putExtra(android.provider.AlarmClock.EXTRA_LENGTH, Math.max(1, seconds));
            i.putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label);
            i.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean setAlarm(Context ctx, int hour, int minute, String label) {
        try {
            Intent i = new Intent(android.provider.AlarmClock.ACTION_SET_ALARM);
            i.putExtra(android.provider.AlarmClock.EXTRA_HOUR, Math.max(0, Math.min(23, hour)));
            i.putExtra(android.provider.AlarmClock.EXTRA_MINUTES, Math.max(0, Math.min(59, minute)));
            i.putExtra(android.provider.AlarmClock.EXTRA_MESSAGE, label);
            i.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void webSearch(Context ctx, String query) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception ignored) {}
    }

    public static void startVoiceInput(Activity activity, int requestCode) {
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "J.A.R.V.I.S. — Awaiting command...");
            activity.startActivityForResult(i, requestCode);
        } catch (Exception ignored) {}
    }

    public static String cycleRingerMode(Context ctx) {
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return "N/A";
            int mode = am.getRingerMode();
            int next;
            String label;
            if (mode == AudioManager.RINGER_MODE_NORMAL) {
                next = AudioManager.RINGER_MODE_VIBRATE;
                label = "VIBRATE";
            } else if (mode == AudioManager.RINGER_MODE_VIBRATE) {
                next = AudioManager.RINGER_MODE_SILENT;
                label = "SILENT";
            } else {
                next = AudioManager.RINGER_MODE_NORMAL;
                label = "AUDIO ON";
            }
            am.setRingerMode(next);
            return label;
        } catch (Exception e) {
            return "AUDIO";
        }
    }

    public static String getRingerLabel(Context ctx) {
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return "AUDIO";
            int mode = am.getRingerMode();
            if (mode == AudioManager.RINGER_MODE_VIBRATE) return "VIBRATE";
            if (mode == AudioManager.RINGER_MODE_SILENT) return "SILENT";
            return "AUDIO";
        } catch (Exception e) {
            return "AUDIO";
        }
    }

    // Simple safe arithmetic evaluator for console commands like "25 * 4 + 12"
    public static Double evalMath(final String expr) {
        String s = expr.replace("×", "*").replace("÷", "/").replaceAll("\\s+", "");
        if (!s.matches("[0-9.+\\-*/()^]+") || s.length() > 64) return null;
        try {
            return new Object() {
                int pos = -1, ch;
                void nextChar() { ch = (++pos < s.length()) ? s.charAt(pos) : -1; }
                boolean eat(int c) {
                    while (ch == ' ') nextChar();
                    if (ch == c) { nextChar(); return true; }
                    return false;
                }
                double parse() {
                    nextChar();
                    double x = parseExpression();
                    if (pos < s.length()) throw new RuntimeException("bad");
                    return x;
                }
                double parseExpression() {
                    double x = parseTerm();
                    for (;;) {
                        if (eat('+')) x += parseTerm();
                        else if (eat('-')) x -= parseTerm();
                        else return x;
                    }
                }
                double parseTerm() {
                    double x = parseFactor();
                    for (;;) {
                        if (eat('*')) x *= parseFactor();
                        else if (eat('/')) x /= parseFactor();
                        else return x;
                    }
                }
                double parseFactor() {
                    if (eat('+')) return parseFactor();
                    if (eat('-')) return -parseFactor();
                    double x;
                    int start = this.pos;
                    if (eat('(')) {
                        x = parseExpression();
                        eat(')');
                    } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                        while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                        x = Double.parseDouble(s.substring(start, this.pos));
                    } else throw new RuntimeException("bad");
                    if (eat('^')) x = Math.pow(x, parseFactor());
                    return x;
                }
            }.parse();
        } catch (Exception e) {
            return null;
        }
    }
}
