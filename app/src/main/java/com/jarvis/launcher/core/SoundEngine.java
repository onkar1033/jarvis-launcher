package com.jarvis.launcher.core;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SoundEngine {
    private static final int SAMPLE_RATE = 22050;
    private final LauncherPrefs prefs;
    private final Vibrator vibrator;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public SoundEngine(Context context, LauncherPrefs prefs) {
        this.prefs = prefs;
        Vibrator v = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) v = vm.getDefaultVibrator();
            } else {
                v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            }
        } catch (Exception ignored) {}
        this.vibrator = v;
    }

    public void haptic(View view, boolean strong) {
        if (!prefs.isHaptics()) return;
        try {
            if (vibrator != null && vibrator.hasVibrator()) {
                int dur = strong ? 24 : 10;
                int amp = strong ? 180 : 90;
                vibrator.vibrate(VibrationEffect.createOneShot(dur, amp));
            } else if (view != null) {
                view.performHapticFeedback(
                    strong ? HapticFeedbackConstants.LONG_PRESS : HapticFeedbackConstants.KEYBOARD_TAP
                );
            }
        } catch (Exception ignored) {}
    }

    public void playTick() {
        if (!prefs.isSfxEnabled()) return;
        playChirp(1180, 1650, 26, 0.14f);
    }

    public void playConfirm() {
        if (!prefs.isSfxEnabled()) return;
        playTwoTone(660, 990, 40, 55, 0.18f);
    }

    public void playOpen() {
        if (!prefs.isSfxEnabled()) return;
        playChirp(380, 1120, 75, 0.16f);
    }

    public void playAlert() {
        if (!prefs.isSfxEnabled()) return;
        playTwoTone(420, 260, 60, 80, 0.18f);
    }

    public void playBoot() {
        if (!prefs.isSfxEnabled()) return;
        executor.execute(() -> {
            try {
                int durMs = 420;
                int count = SAMPLE_RATE * durMs / 1000;
                short[] pcm = new short[count];
                double phase = 0;
                for (int i = 0; i < count; i++) {
                    double t = (double) i / count;
                    double freq = 220 + 880 * (t * t) + 120 * Math.sin(t * Math.PI * 6);
                    double env = Math.sin(Math.PI * t) * (1.0 - 0.15 * Math.sin(t * 28));
                    phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
                    double s = Math.sin(phase) * 0.7 + Math.sin(phase * 2.0) * 0.3;
                    pcm[i] = (short) (s * env * 0.18 * Short.MAX_VALUE);
                }
                writeTrack(pcm);
            } catch (Exception ignored) {}
        });
    }

    private void playChirp(final double startHz, final double endHz, final int durMs, final float vol) {
        executor.execute(() -> {
            try {
                int count = SAMPLE_RATE * durMs / 1000;
                short[] pcm = new short[count];
                double phase = 0;
                for (int i = 0; i < count; i++) {
                    double t = (double) i / count;
                    double freq = startHz + (endHz - startHz) * t;
                    double env = Math.sin(Math.PI * t);
                    phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
                    pcm[i] = (short) (Math.sin(phase) * env * vol * Short.MAX_VALUE);
                }
                writeTrack(pcm);
            } catch (Exception ignored) {}
        });
    }

    private void playTwoTone(final double f1, final double f2, final int d1, final int d2, final float vol) {
        executor.execute(() -> {
            try {
                int c1 = SAMPLE_RATE * d1 / 1000;
                int c2 = SAMPLE_RATE * d2 / 1000;
                short[] pcm = new short[c1 + c2];
                double phase = 0;
                for (int i = 0; i < c1; i++) {
                    double t = (double) i / c1;
                    phase += 2.0 * Math.PI * f1 / SAMPLE_RATE;
                    pcm[i] = (short) (Math.sin(phase) * Math.sin(Math.PI * t) * vol * Short.MAX_VALUE);
                }
                for (int i = 0; i < c2; i++) {
                    double t = (double) i / c2;
                    phase += 2.0 * Math.PI * f2 / SAMPLE_RATE;
                    pcm[c1 + i] = (short) (Math.sin(phase) * Math.sin(Math.PI * t) * vol * Short.MAX_VALUE);
                }
                writeTrack(pcm);
            } catch (Exception ignored) {}
        });
    }

    private void writeTrack(short[] pcm) {
        int byteLen = pcm.length * 2;
        AudioTrack track = new AudioTrack.Builder()
            .setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            .setAudioFormat(new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build())
            .setBufferSizeInBytes(Math.max(byteLen, AudioTrack.getMinBufferSize(
                SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build();
        track.write(pcm, 0, pcm.length);
        track.play();
        try { Thread.sleep(Math.max(40, pcm.length * 1000L / SAMPLE_RATE + 30)); } catch (InterruptedException ignored) {}
        track.stop();
        track.release();
    }
}
