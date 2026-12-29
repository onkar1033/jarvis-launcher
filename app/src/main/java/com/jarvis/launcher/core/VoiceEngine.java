package com.jarvis.launcher.core;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class VoiceEngine {
    private final LauncherPrefs prefs;
    private TextToSpeech tts;
    private boolean ready = false;

    public VoiceEngine(Context ctx, LauncherPrefs prefs) {
        this.prefs = prefs;
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int res = tts.setLanguage(Locale.UK);
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.US);
                    }
                    ready = true;
                }
            });
        } catch (Exception ignored) {}
    }

    public void speak(String text) {
        if (!prefs.isTtsEnabled() || !ready || tts == null || text == null) return;
        try {
            String clean = text.replace("//", " ").replace("°C", " degrees Celsius")
                .replace("→", " to ").replace("•", ",").replaceAll("[\\[\\]|>_*#]", " ");
            if (clean.length() > 220) clean = clean.substring(0, 220);
            tts.setPitch(prefs.getTtsPitch() / 100f);
            tts.setSpeechRate(prefs.getTtsRate() / 100f);
            tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "jarvis_" + System.currentTimeMillis());
        } catch (Exception ignored) {}
    }

    public void stop() {
        try { if (tts != null) tts.stop(); } catch (Exception ignored) {}
    }

    public void shutdown() {
        try { if (tts != null) tts.shutdown(); } catch (Exception ignored) {}
    }
}
