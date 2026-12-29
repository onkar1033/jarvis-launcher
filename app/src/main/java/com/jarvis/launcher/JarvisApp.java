package com.jarvis.launcher;

import android.app.Application;

import com.jarvis.launcher.core.JarvisBrain;
import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.SoundEngine;
import com.jarvis.launcher.core.VoiceEngine;
import com.jarvis.launcher.data.AppRepository;

public class JarvisApp extends Application {
    public LauncherPrefs prefs;
    public SoundEngine sound;
    public VoiceEngine voice;
    public JarvisBrain brain;
    public AppRepository apps;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new LauncherPrefs(this);
        sound = new SoundEngine(this, prefs);
        voice = new VoiceEngine(this, prefs);
        apps = new AppRepository(this, prefs);
        brain = new JarvisBrain(this);
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
        if (voice != null) voice.shutdown();
    }
}
