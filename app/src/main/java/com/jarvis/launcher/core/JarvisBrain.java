package com.jarvis.launcher.core;

import android.content.Context;
import android.provider.Settings;

import com.jarvis.launcher.JarvisApp;
import com.jarvis.launcher.data.AppEntry;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fully offline, multi-level Natural Language Understanding & Reasoning Engine for J.A.R.V.I.S. OS.
 * Supports BASIC, TACTICAL, GENIUS, and OMNI_AI intelligence tiers, spell-tolerance (Levenshtein),
 * natural math/percent/GST, unit conversion, persistent Memory Vault notes, self-customization,
 * smart diagnostics, timers/alarms/navigation, and multi-turn conversation memory.
 */
public class JarvisBrain {
    public static class Line {
        public final String tag;
        public final String text;
        public final String kind; // "primary", "accent", "ok", "alert", "muted", "text"
        public Line(String tag, String text, String kind) {
            this.tag = tag; this.text = text; this.kind = kind;
        }
    }

    public static class Response {
        public String intent = "UNKNOWN";
        public int confidence = 0;
        public List<Line> lines = new ArrayList<>();
        public String speech = null;
        public boolean uiChanged = false;
        public boolean closeConsole = false;
        public boolean openDrawer = false;
        public boolean openCustomize = false;
        public boolean clearLog = false;
        public List<String> suggestions = new ArrayList<>();

        public Response add(String tag, String text, String kind) {
            lines.add(new Line(tag, text, kind));
            return this;
        }
    }

    private final JarvisApp app;
    private final LauncherPrefs prefs;
    private final Random rng = new SecureRandom();
    private Double lastNumber = null;
    private AppEntry lastApp = null;
    private String lastSpeech = null;

    public JarvisBrain(JarvisApp app) {
        this.app = app;
        this.prefs = app.prefs;
    }

    public String getProactiveBrief(Context ctx) {
        TelemetryHelper.Snapshot s = TelemetryHelper.capture(ctx);
        int hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int notes = prefs.getNotes().size();
        if (s.batteryPct <= 18 && !s.charging) {
            return "ALERT // POWER CRITICAL (" + s.batteryPct + "%) — CONNECT CHARGER, " + prefs.getCallsign();
        }
        if (s.batteryTempC >= 40f) {
            return "THERMAL // CORE " + String.format(Locale.US, "%.1f°C", s.batteryTempC) + " — REDUCING FX LOAD RECOMMENDED";
        }
        if (s.ramUsedPct >= 82) {
            return "MEMORY // HIGH LOAD (" + s.ramUsedPct + "%) — CLOSE BACKGROUND TASKS";
        }
        if (notes > 0 && hr >= 6 && hr < 12) {
            return "BRIEF // " + notes + " NOTE(S) IN VAULT • BAT " + s.batteryPct + "% • " + s.netLabel;
        }
        if (s.charging) {
            return "PWR // CHARGING " + s.batteryPct + "% • " + String.format(Locale.US, "%.1f°C", s.batteryTempC) + " • ALL SYSTEMS NOMINAL";
        }
        String mood = hr < 5 ? "LATE OPS ACTIVE" : (hr < 12 ? "MORNING BRIEF READY" : (hr < 18 ? "PEAK OPS WINDOW" : "EVENING MODE"));
        return mood + " // " + prefs.getAiShortLabel() + " • " + s.netLabel + " • " + String.format(Locale.US, "%.0fG FREE", s.storageFreeGb);
    }

    public Response process(Context ctx, String rawInput) {
        Response res = new Response();
        String raw = rawInput == null ? "" : rawInput.trim();
        if (raw.isEmpty()) return res;

        int rank = prefs.getAiRank(); // 1 BASIC, 2 TACTICAL, 3 GENIUS, 4 OMNI_AI
        String low = raw.toLowerCase(Locale.US)
            .replaceAll("^(hey |hi |ok |okay |yo )?jarvis[,\\s]+", "")
            .replaceAll("\\s+(please|now|for me|right now|thanks|buddy)$", "")
            .trim();
        String cs = prefs.getCallsign();

        // 0. Instant basic commands
        if (low.equals("clear") || low.equals("cls")) {
            res.intent = "CLEAR_BUFFER"; res.confidence = 100; res.clearLog = true;
            return res;
        }
        if (low.equals("help") || low.equals("?") || low.contains("what can you do") || low.contains("commands")) {
            return handleHelp(res, rank);
        }

        // 1. Follow-up memory (OMNI/GENIUS)
        if (rank >= 3) {
            if ((low.equals("open it") || low.equals("launch it") || low.equals("start it")) && lastApp != null) {
                res.intent = "FOLLOWUP_LAUNCH"; res.confidence = 96;
                res.add("MEM", "Re-engaging " + lastApp.displayLabel + ", " + cs + ".", "ok");
                res.speech = "Opening " + lastApp.displayLabel;
                app.apps.launch(lastApp);
                res.closeConsole = true;
                return res;
            }
            if ((low.equals("repeat") || low.equals("say that again") || low.equals("what did you say")) && lastSpeech != null) {
                res.intent = "REPEAT_SPEECH"; res.confidence = 95;
                res.add("TTS", lastSpeech, "primary");
                res.speech = lastSpeech;
                return res;
            }
            if (lastNumber != null && low.matches("^(plus|add|minus|subtract|times|multiply by|divide by|\\+|\\-|\\*|/)\\s*[0-9.]+.*$")) {
                String expr = lastNumber + " " + low
                    .replace("plus", "+").replace("add", "+")
                    .replace("minus", "-").replace("subtract", "-")
                    .replace("multiply by", "*").replace("times", "*")
                    .replace("divide by", "/");
                Double val = SystemActions.evalMath(expr);
                if (val != null) {
                    lastNumber = val;
                    String fmt = formatNum(val);
                    res.intent = "CHAIN_CALC"; res.confidence = 97;
                    res.add("CALC", expr + " = " + fmt, "ok");
                    res.speech = "That equals " + fmt;
                    res.suggestions.add("* 2"); res.suggestions.add("+ 18%");
                    return saveSpeech(res);
                }
            }
        }

        // 2. Social / Persona conversation
        if (rank >= 2 && matchesAny(low, "hello", "hi", "hey", "good morning", "good evening", "good afternoon", "who are you", "are you there", "wake up", "how are you", "status check")) {
            TelemetryHelper.Snapshot s = TelemetryHelper.capture(ctx);
            res.intent = "PERSONA_GREET"; res.confidence = 96;
            if (low.contains("who are you")) {
                res.add("AI", "I am J.A.R.V.I.S. — Just A Rather Very Intelligent System, operating locally at " + prefs.getAiShortLabel() + " clearance.", "primary");
                res.speech = "I am Jarvis, your personal AI operating system, " + cs + ".";
            } else {
                String msg = "At your service, " + cs + ". Core at " + s.batteryPct + "%, memory at " + s.ramUsedPct + "%, link " + s.netLabel + ".";
                res.add("AI", msg, "primary");
                if (rank >= 4) res.add("INTEL", getProactiveBrief(ctx), "accent");
                res.speech = "Always online and at your service, " + cs + ". Battery is at " + s.batteryPct + " percent.";
            }
            res.suggestions.add("diag"); res.suggestions.add("briefing"); res.suggestions.add("show notes");
            return saveSpeech(res);
        }

        // 3. Briefing & Smart Diagnostics
        if (matchesAny(low, "diag", "status", "sys", "briefing", "brief", "report", "health", "battery", "ram", "memory", "storage", "temp", "network", "wifi status", "how is my phone")) {
            return handleDiagnostics(ctx, res, rank, low, cs);
        }

        // 4. Flashlight / Torch (NL understanding)
        if (matchesAny(low, "torch", "flashlight", "flash light", "light on", "light off", "dark here", "cant see", "can't see", "need light", "lamp")) {
            boolean wantOn = low.contains(" on") || low.contains("dark") || low.contains("cant see") || low.contains("can't see") || low.contains("need light");
            boolean wantOff = low.contains(" off") || low.contains("disable") || low.contains("kill");
            if ((wantOn && SystemActions.isTorchOn()) || (wantOff && !SystemActions.isTorchOn())) {
                res.intent = "TORCH_STATE"; res.confidence = 94;
                res.add("OPT", "Flashlight is already " + (SystemActions.isTorchOn() ? "ACTIVE" : "OFF") + ", " + cs + ".", "primary");
                res.speech = "Torch is already " + (SystemActions.isTorchOn() ? "on" : "off") + ".";
            } else {
                boolean ok = SystemActions.toggleTorch(ctx);
                res.intent = "TORCH_TOGGLE"; res.confidence = 98;
                String st = SystemActions.isTorchOn() ? "ENGAGED" : "DISENGAGED";
                res.add("OPT", ok ? ("Torch " + st + ".") : "Flashlight hardware unavailable.", ok ? "ok" : "alert");
                res.speech = ok ? ("Torch " + st.toLowerCase(Locale.US)) : "Flashlight unavailable.";
            }
            res.uiChanged = true;
            return saveSpeech(res);
        }

        // 5. Persistent Memory / Notes Vault (GENIUS / OMNI)
        if (rank >= 3) {
            Response noteRes = tryHandleNotes(res, low, raw, cs);
            if (noteRes != null) return saveSpeech(noteRes);
        }

        // 6. Self-customization via natural language (GENIUS / OMNI)
        if (rank >= 2) {
            Response uiRes = tryHandleSelfCustomize(res, low, rank, cs);
            if (uiRes != null) return saveSpeech(uiRes);
        }

        // 7. Timers & Alarms (GENIUS / OMNI)
        if (rank >= 3) {
            Response timeRes = tryHandleTimerOrAlarm(ctx, res, low, cs);
            if (timeRes != null) return saveSpeech(timeRes);
        }

        // 8. Natural language math, percentages, GST & unit conversion (GENIUS / OMNI)
        if (rank >= 3) {
            Response convRes = tryHandleConversion(res, low);
            if (convRes != null) return saveSpeech(convRes);
            Response pctRes = tryHandlePercentage(res, low);
            if (pctRes != null) return saveSpeech(res);
        }

        // Pure arithmetic expression (all levels)
        String cleanMath = low.replaceFirst("^(calc|calculate|compute|what is|what's|solve)\\s+", "").trim();
        Double math = SystemActions.evalMath(cleanMath);
        if (math != null) {
            lastNumber = math;
            String fmt = formatNum(math);
            res.intent = "ARITHMETIC"; res.confidence = 99;
            res.add("CALC", cleanMath + " = " + fmt, "ok");
            res.speech = "The answer is " + fmt;
            if (rank >= 3) { res.suggestions.add("* 2"); res.suggestions.add("+ 18%"); }
            return saveSpeech(res);
        }

        // 9. Smart Utilities (time, date, dice, coin, password, Stark facts)
        Response utilRes = tryHandleUtilities(res, low, rank, cs);
        if (utilRes != null) return saveSpeech(utilRes);

        // 10. System Settings / Hardware Shortcuts
        if (matchesAny(low, "wifi", "wi-fi", "internet settings")) {
            res.intent = "OPEN_WIFI"; res.confidence = 97;
            res.add("NET", "Opening Wi-Fi subsystem.", "primary");
            SystemActions.openSettings(ctx, Settings.ACTION_WIFI_SETTINGS);
            return res;
        }
        if (matchesAny(low, "bluetooth", "bt")) {
            res.intent = "OPEN_BT"; res.confidence = 97;
            res.add("NET", "Opening Bluetooth array.", "primary");
            SystemActions.openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS);
            return res;
        }
        if (matchesAny(low, "sound", "audio", "silent", "vibrate", "mute", "ring")) {
            String mode = SystemActions.cycleRingerMode(ctx);
            res.intent = "AUDIO_MODE"; res.confidence = 96;
            res.add("AUD", "Audio profile switched → " + mode, "ok");
            res.speech = "Audio set to " + mode.toLowerCase(Locale.US);
            res.uiChanged = true;
            return saveSpeech(res);
        }
        if (matchesAny(low, "display", "brightness", "screen settings")) {
            res.intent = "OPEN_DISPLAY"; res.confidence = 95;
            res.add("SYS", "Opening Display calibration.", "primary");
            SystemActions.openSettings(ctx, Settings.ACTION_DISPLAY_SETTINGS);
            return res;
        }
        if (low.equals("settings") || low.equals("open settings") || low.equals("system settings")) {
            res.intent = "OPEN_SETTINGS"; res.confidence = 98;
            res.add("SYS", "Opening Android system settings.", "primary");
            SystemActions.openSettings(ctx, Settings.ACTION_SETTINGS);
            return res;
        }
        if (matchesAny(low, "camera", "take a photo", "take photo", "selfie", "cam")) {
            res.intent = "OPEN_CAMERA"; res.confidence = 97;
            res.add("OPT", "Activating optical sensor (Camera).", "ok");
            res.speech = "Activating camera.";
            SystemActions.openCamera(ctx);
            res.closeConsole = true;
            return saveSpeech(res);
        }
        if (low.equals("apps") || low.equals("drawer") || low.equals("all apps") || low.equals("show apps")) {
            res.intent = "OPEN_DRAWER"; res.confidence = 98; res.openDrawer = true;
            return res;
        }
        if (low.equals("customize") || low.equals("config") || low.equals("studio") || low.equals("hud settings")) {
            res.intent = "OPEN_STUDIO"; res.confidence = 98; res.openCustomize = true;
            return res;
        }

        // 11. Call / Dial / Navigate / Web search
        Matcher callNum = Pattern.compile("^(call|dial|ring)\\s+([+0-9\\s-]{3,})$").matcher(low);
        if (callNum.matches()) {
            String num = callNum.group(2).trim();
            res.intent = "DIAL_NUMBER"; res.confidence = 96;
            res.add("COM", "Preparing dial link to " + num, "ok");
            res.speech = "Dialing " + num;
            SystemActions.dialNumber(ctx, num);
            return saveSpeech(res);
        }
        Matcher navM = Pattern.compile("^(navigate to|directions to|take me to|route to|map)\\s+(.+)$").matcher(low);
        if (navM.matches()) {
            String dest = navM.group(2).trim();
            res.intent = "NAVIGATE"; res.confidence = 95;
            res.add("NAV", "Plotting route to " + dest.toUpperCase(Locale.US) + "...", "ok");
            res.speech = "Plotting navigation route to " + dest;
            SystemActions.navigateTo(ctx, dest);
            return saveSpeech(res);
        }
        Matcher webM = Pattern.compile("^(s|search|google|find|look up|lookup|who is|what is)\\s+(.+)$").matcher(low);
        if (webM.matches()) {
            String q = webM.group(2).trim();
            // First check if user actually meant "open/find app"
            if (low.startsWith("find ") || low.startsWith("where is ")) {
                AppEntry appHit = findFuzzyApp(q, rank >= 2);
                if (appHit != null) {
                    lastApp = appHit;
                    res.intent = "APP_LAUNCH"; res.confidence = 92;
                    res.add("EXE", "Located " + appHit.displayLabel + " [" + appHit.category + "]. Launching.", "ok");
                    res.speech = "Launching " + appHit.displayLabel;
                    app.apps.launch(appHit);
                    res.closeConsole = true;
                    return saveSpeech(res);
                }
            }
            res.intent = "WEB_SEARCH"; res.confidence = 90;
            res.add("WEB", "Querying external uplink for: " + q, "primary");
            res.speech = "Searching the web for " + q;
            SystemActions.webSearch(ctx, q);
            return saveSpeech(res);
        }

        // 12. Fuzzy App Launch (extract app name after open/launch/start/run/play)
        String appTarget = low.replaceFirst("^(open|launch|start|run|execute|boot|play|go to|i want to use|open my)\\s+", "").trim();
        AppEntry hit = findFuzzyApp(appTarget, rank >= 2);
        if (hit != null) {
            lastApp = hit;
            res.intent = "APP_LAUNCH";
            res.confidence = hit.displayLabel.equalsIgnoreCase(appTarget) ? 99 : 87;
            res.add("EXE", "Engaging module: " + hit.displayLabel + " [" + hit.category + "]", "ok");
            res.speech = "Opening " + hit.displayLabel;
            app.apps.launch(hit);
            res.closeConsole = true;
            return saveSpeech(res);
        }

        // 13. Fallback intelligent guidance
        res.intent = "FALLBACK"; res.confidence = 28;
        if (rank >= 4) {
            res.add("AI", "I couldn't map '" + raw + "' locally, " + cs + ". I can run diagnostics, switch themes, calculate math/units, store notes, set timers, or search the web.", "accent");
            res.suggestions.add("s " + raw);
            res.suggestions.add("help");
            res.suggestions.add("diag");
            res.speech = "Command not mapped locally. Would you like me to search the web?";
        } else {
            res.add("ERR", "Unknown command '" + raw + "'. Try 'help' or 's " + raw + "'.", "alert");
        }
        return saveSpeech(res);
    }

    private Response handleHelp(Response res, int rank) {
        res.intent = "HELP"; res.confidence = 100;
        res.add("AI", "CLEARANCE: " + prefs.getAiShortLabel() + " // ACTIVE NEURAL MODULES:", "primary");
        res.add("CMD", "Apps     : 'open whatsapp', 'whtsap' (typo tolerant!), 'camera'", "text");
        res.add("CMD", "Hardware : 'torch' / 'its dark here', 'wifi', 'bt', 'sound', 'dial 100'", "text");
        res.add("CMD", "System   : 'diag' / 'how is my phone' / 'briefing'", "text");
        res.add("CMD", "Themes   : 'theme endgame|quantum|gold|cyan|emerald|violet|crimson'", "text");
        if (rank >= 3) {
            res.add("CMD", "Customize: 'reactor helmet|quantum|triangle', 'bg 3d|hex|radar'", "accent");
            res.add("CMD", "Math/Conv: '15% of 2400', '1200 + 18% gst', '100 km to miles', '72 f to c'", "accent");
            res.add("CMD", "Memory   : 'remember <text>', 'show notes', 'delete note 1'", "accent");
            res.add("CMD", "Clock/Nav: 'timer 5 minutes', 'alarm 7:30 am', 'navigate to airport'", "accent");
            res.add("CMD", "Utils    : 'password', 'roll dice', 'flip coin', 'stark fact', 'days to new year'", "accent");
        }
        res.suggestions.add("diag"); res.suggestions.add("theme quantum"); res.suggestions.add("15% of 4500");
        return res;
    }

    private Response handleDiagnostics(Context ctx, Response res, int rank, String low, String cs) {
        TelemetryHelper.Snapshot s = TelemetryHelper.capture(ctx);
        res.intent = "SYSTEM_DIAGNOSTIC"; res.confidence = 99;
        res.add("DEV", s.deviceModel + " // " + s.androidVer + " // " + s.cores + " CORES // UP " + s.uptime, "primary");
        String batKind = s.batteryPct <= 20 ? "alert" : (s.charging ? "ok" : "primary");
        res.add("PWR", String.format(Locale.US, "Battery: %d%% (%s) | %.1f°C | %dmV",
            s.batteryPct, s.charging ? "CHARGING" : "DISCHARGING", s.batteryTempC, s.batteryVoltMv), batKind);
        res.add("MEM", String.format(Locale.US, "RAM: %.1f / %.1f GB (%d%% load)",
            s.ramUsedGb, s.ramTotalGb, s.ramUsedPct), s.ramUsedPct > 80 ? "accent" : "text");
        res.add("STO", String.format(Locale.US, "Storage Free: %.1f / %.1f GB (%d%% used)",
            s.storageFreeGb, s.storageTotalGb, s.storageUsedPct), "text");
        res.add("NET", "Uplink: " + s.netLabel, "ok");

        if (rank >= 4) {
            String advice;
            if (s.batteryPct <= 20 && !s.charging) advice = "Recommend enabling power-saver FX ('preset stealth') and connecting charger.";
            else if (s.batteryTempC >= 39f) advice = "Thermal load elevated. Consider lowering animation speed in HUD Studio.";
            else if (s.ramUsedPct >= 80) advice = "RAM pressure detected. Closing background apps will improve fluidity.";
            else advice = "All subsystems performing optimally, " + cs + ".";
            res.add("AI", advice, "accent");
            res.speech = "Systems nominal, " + cs + ". Battery at " + s.batteryPct + " percent, "
                + Math.round(s.batteryTempC) + " degrees Celsius, RAM at " + s.ramUsedPct + " percent. " + advice;
        } else {
            res.speech = "Battery " + s.batteryPct + " percent, RAM " + s.ramUsedPct + " percent.";
        }
        res.suggestions.add("preset stealth"); res.suggestions.add("theme gold");
        return saveSpeech(res);
    }

    private Response tryHandleNotes(Response res, String low, String raw, String cs) {
        if (low.startsWith("remember ") || low.startsWith("note ") || low.startsWith("take a note ") || low.startsWith("save note ") || low.startsWith("jot down ")) {
            String body = raw.replaceFirst("(?i)^(hey |ok )?(jarvis[,\\s]+)?(remember|take a note|save note|jot down|note)\\s+(that\\s+|to\\s+)?", "").trim();
            if (!body.isEmpty()) {
                prefs.addNote(body);
                res.intent = "NOTE_SAVE"; res.confidence = 97;
                res.add("MEM", "Archived in Vault #" + prefs.getNotes().size() + ": \"" + body + "\"", "ok");
                res.speech = "Noted and stored, " + cs + ".";
                res.suggestions.add("show notes");
                return res;
            }
        }
        if (matchesAny(low, "show notes", "my notes", "list notes", "read notes", "vault", "notes")) {
            List<String> notes = prefs.getNotes();
            res.intent = "NOTE_LIST"; res.confidence = 98;
            if (notes.isEmpty()) {
                res.add("MEM", "Memory vault is empty. Say 'remember buy milk' to store one.", "muted");
                res.speech = "Your memory vault is currently empty, " + cs + ".";
            } else {
                res.add("MEM", notes.size() + " RECORD(S) IN STARK VAULT:", "primary");
                for (int i = 0; i < notes.size(); i++) {
                    res.add("N" + (i + 1), notes.get(i), "text");
                }
                res.speech = "You have " + notes.size() + " notes saved. Latest: " + notes.get(notes.size() - 1);
                res.suggestions.add("delete note 1");
            }
            return res;
        }
        Matcher delM = Pattern.compile("^(delete|remove|erase) note\\s+(\\d+)$").matcher(low);
        if (delM.matches()) {
            int idx = Integer.parseInt(delM.group(2));
            boolean ok = prefs.removeNote(idx);
            res.intent = "NOTE_DELETE"; res.confidence = 96;
            res.add("MEM", ok ? ("Removed Vault entry #" + idx + ".") : ("No entry #" + idx + " found."), ok ? "ok" : "alert");
            return res;
        }
        if (low.equals("clear notes") || low.equals("wipe notes")) {
            prefs.clearNotes();
            res.intent = "NOTE_CLEAR"; res.confidence = 98;
            res.add("MEM", "Memory vault purged.", "accent");
            return res;
        }
        return null;
    }

    private Response tryHandleSelfCustomize(Response res, String low, int rank, String cs) {
        if (low.contains("theme") || low.contains("color") || low.contains("colour") || low.contains("make it look") || low.contains("switch to ") && matchesAny(low, "gold", "red", "purple", "green", "blue", "cyan", "ice", "quantum", "endgame", "stealth", "amber", "silver")) {
            String picked = null;
            if (low.contains("endgame") || low.contains("holo")) picked = "ENDGAME_NANO";
            else if (low.contains("quantum") || low.contains("prism") || low.contains("cyber")) picked = "NEON_HYPER";
            else if (low.contains("gold") || low.contains("iron man") || low.contains("85")) picked = "MARK_LXXXV";
            else if (low.contains("amber") || low.contains("orange") || low.contains("hulk")) picked = "HULKBUSTER";
            else if (low.contains("emerald") || low.contains("green") || low.contains("stealth") || low.contains("matrix")) picked = "STEALTH_EMERALD";
            else if (low.contains("violet") || low.contains("purple") || low.contains("vibranium")) picked = "VIBRANIUM";
            else if (low.contains("crimson") || low.contains("red") || low.contains("ultron")) picked = "ULTRON_CRIMSON";
            else if (low.contains("ice") || low.contains("frost")) picked = "ARC_ICE";
            else if (low.contains("silver") || low.contains("titanium") || low.contains("white")) picked = "STARK_SILVER";
            else if (low.contains("cyan") || low.contains("blue") || low.contains("mark 7")) picked = "MARK_VII";

            if (picked != null || low.contains("next") || low.contains("cycle") || low.equals("theme")) {
                prefs.setUseCustomColors(false);
                if (picked != null) prefs.setThemeId(picked);
                else prefs.cycleTheme();
                ThemePreset tp = ThemePreset.byId(prefs.getThemeId());
                res.intent = "THEME_SWITCH"; res.confidence = 97; res.uiChanged = true;
                res.add("UI", "HUD palette reconfigured → " + tp.name + " [" + tp.code + "]", "ok");
                res.speech = "Switching interface to " + tp.name + ".";
                return res;
            }
        }
        if (low.contains("preset")) {
            if (low.contains("endgame") || low.contains("command")) prefs.applyStylePreset("ENDGAME_COMMAND");
            else if (low.contains("quantum") || low.contains("cyber")) prefs.applyStylePreset("QUANTUM_CYBER");
            else if (low.contains("gold")) prefs.applyStylePreset("STARK_GOLD");
            else if (low.contains("stealth") || low.contains("min")) prefs.applyStylePreset("MINIMAL_STEALTH");
            else if (low.contains("daily")) prefs.applyStylePreset("DAILY_DRIVER");
            else prefs.applyStylePreset("TACTICAL_HUD");
            res.intent = "PRESET_APPLY"; res.confidence = 98; res.uiChanged = true;
            res.add("UI", "Full HUD architecture preset engaged, " + cs + ".", "ok");
            res.speech = "Preset activated.";
            return res;
        }
        if (rank >= 3 && (low.contains("reactor") || low.contains("core style"))) {
            if (low.contains("helmet") || low.contains("hud")) prefs.setReactorStyle("STARK_HELMET");
            else if (low.contains("quantum") || low.contains("lattice")) prefs.setReactorStyle("QUANTUM_LATTICE");
            else if (low.contains("tri")) prefs.setReactorStyle("MARK_VI_TRI");
            else if (low.contains("nano") || low.contains("mark l")) prefs.setReactorStyle("MARK_L_NANO");
            else if (low.contains("orbit")) prefs.setReactorStyle("ORBITAL");
            else if (low.contains("min") || low.contains("pulse")) prefs.setReactorStyle("MINIMAL_PULSE");
            else if (low.contains("1") || low.contains("classic")) prefs.setReactorStyle("MARK_I");
            else if (low.contains("boost") || low.contains("fast")) prefs.setReactorSpeed(210);
            else if (low.contains("slow")) prefs.setReactorSpeed(60);
            else prefs.setReactorStyle("MARK_VII");
            res.intent = "REACTOR_CONFIG"; res.confidence = 95; res.uiChanged = true;
            res.add("ARC", "Arc Reactor reconfigured → " + prefs.getReactorStyle(), "ok");
            res.speech = "Arc reactor updated.";
            return res;
        }
        if (rank >= 3 && (low.startsWith("bg ") || low.contains("background") || low.contains("grid"))) {
            if (low.contains("3d") || low.contains("horizon") || low.contains("perspective")) prefs.setBgMode("PERSPECTIVE_GRID");
            else if (low.contains("hex")) prefs.setBgMode("HEX_MATRIX");
            else if (low.contains("radar")) prefs.setBgMode("RADAR_SWEEP");
            else if (low.contains("circuit")) prefs.setBgMode("CIRCUIT_BOARD");
            else if (low.contains("star")) prefs.setBgMode("STARFIELD");
            else if (low.contains("wallpaper")) prefs.setBgMode("WALLPAPER");
            else if (low.contains("solid") || low.contains("dark") || low.contains("void")) prefs.setBgMode("SOLID_VOID");
            else prefs.setBgMode("CARBON_GRID");
            res.intent = "BG_CONFIG"; res.confidence = 95; res.uiChanged = true;
            res.add("FX", "Backdrop engine set → " + prefs.getBgMode(), "ok");
            return res;
        }
        if (rank >= 3 && (low.contains("scanline") || low.contains("particle") || low.contains("waveform") || low.contains("dials"))) {
            boolean off = low.contains("off") || low.contains("disable") || low.contains("hide");
            if (low.contains("scanline")) prefs.setScanlines(!off);
            if (low.contains("particle")) prefs.setParticles(!off);
            if (low.contains("waveform")) prefs.setShowWaveform(!off);
            if (low.contains("dial")) prefs.setShowFlankDials(!off);
            res.intent = "FX_TOGGLE"; res.confidence = 94; res.uiChanged = true;
            res.add("FX", "Visual FX layer updated (" + (off ? "OFF" : "ON") + ").", "ok");
            return res;
        }
        if (rank >= 3 && (low.contains("intelligence") || low.contains("iq ") || low.contains("ai level"))) {
            if (low.contains("basic") || low.contains("1")) prefs.setAiLevel("BASIC");
            else if (low.contains("tactical") || low.contains("2")) prefs.setAiLevel("TACTICAL");
            else if (low.contains("genius") || low.contains("3")) prefs.setAiLevel("GENIUS");
            else prefs.setAiLevel("OMNI_AI");
            res.intent = "AI_LEVEL"; res.confidence = 99; res.uiChanged = true;
            res.add("AI", "Cognitive tier switched → " + prefs.getAiShortLabel(), "accent");
            res.speech = "Intelligence level set to " + prefs.getAiShortLabel().replace("IQ:", "");
            return res;
        }
        return null;
    }

    private Response tryHandleTimerOrAlarm(Context ctx, Response res, String low, String cs) {
        Matcher timerM = Pattern.compile("timer.*?(\\d+)\\s*(sec|second|seconds|min|minute|minutes|hr|hour|hours)").matcher(low);
        if (timerM.find()) {
            int n = Integer.parseInt(timerM.group(1));
            String unit = timerM.group(2);
            int secs = unit.startsWith("h") ? n * 3600 : (unit.startsWith("m") ? n * 60 : n);
            boolean ok = SystemActions.startTimer(ctx, secs, "J.A.R.V.I.S. Timer");
            res.intent = "SET_TIMER"; res.confidence = 96;
            res.add("CLK", ok ? ("Timer queued for " + n + " " + unit + ".") : "No clock app available.", ok ? "ok" : "alert");
            res.speech = ok ? ("Setting a timer for " + n + " " + unit + ".") : "Timer unavailable.";
            return res;
        }
        Matcher alarmM = Pattern.compile("alarm.*?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").matcher(low);
        if (alarmM.find()) {
            int h = Integer.parseInt(alarmM.group(1));
            int m = alarmM.group(2) != null ? Integer.parseInt(alarmM.group(2)) : 0;
            String ampm = alarmM.group(3);
            if ("pm".equals(ampm) && h < 12) h += 12;
            if ("am".equals(ampm) && h == 12) h = 0;
            boolean ok = SystemActions.setAlarm(ctx, h, m, "J.A.R.V.I.S. Wake");
            res.intent = "SET_ALARM"; res.confidence = 95;
            res.add("CLK", ok ? String.format(Locale.US, "Alarm queued for %02d:%02d.", h, m) : "No clock app available.", ok ? "ok" : "alert");
            res.speech = ok ? ("Setting alarm for " + h + " " + (m == 0 ? "o'clock" : m)) : "Alarm unavailable.";
            return res;
        }
        return null;
    }

    private Response tryHandlePercentage(Response res, String low) {
        // "15% of 2400"
        Matcher m1 = Pattern.compile("([0-9.]+)%\\s*of\\s*([0-9.]+)").matcher(low);
        if (m1.find()) {
            double p = Double.parseDouble(m1.group(1));
            double base = Double.parseDouble(m1.group(2));
            double val = base * (p / 100.0);
            lastNumber = val;
            res.intent = "PERCENT_CALC"; res.confidence = 98;
            res.add("CALC", formatNum(p) + "% of " + formatNum(base) + " = " + formatNum(val), "ok");
            res.speech = formatNum(p) + " percent of " + formatNum(base) + " is " + formatNum(val);
            return res;
        }
        // "1200 + 18% gst" or "1200 - 15%"
        Matcher m2 = Pattern.compile("([0-9.]+)\\s*([+\\-])\\s*([0-9.]+)%").matcher(low);
        if (m2.find()) {
            double base = Double.parseDouble(m2.group(1));
            String op = m2.group(2);
            double p = Double.parseDouble(m2.group(3));
            double delta = base * (p / 100.0);
            double val = "+".equals(op) ? base + delta : base - delta;
            lastNumber = val;
            res.intent = "TAX_DISCOUNT"; res.confidence = 98;
            res.add("CALC", formatNum(base) + " " + op + " " + formatNum(p) + "% (" + formatNum(delta) + ") = " + formatNum(val), "ok");
            res.speech = "Total is " + formatNum(val);
            return res;
        }
        // "sqrt 144" / "square root of 144"
        Matcher m3 = Pattern.compile("(sqrt|square root of)\\s*([0-9.]+)").matcher(low);
        if (m3.find()) {
            double v = Math.sqrt(Double.parseDouble(m3.group(2)));
            lastNumber = v;
            res.intent = "SQRT_CALC"; res.confidence = 99;
            res.add("CALC", "√" + m3.group(2) + " = " + formatNum(v), "ok");
            res.speech = "The square root is " + formatNum(v);
            return res;
        }
        return null;
    }

    private Response tryHandleConversion(Response res, String low) {
        Matcher m = Pattern.compile("([0-9.]+)\\s*(km|mi|miles|m|cm|ft|in|kg|lb|lbs|g|c|f)\\s+(?:to|in)\\s+(km|mi|miles|m|cm|ft|in|kg|lb|lbs|g|c|f)").matcher(low);
        if (!m.find()) return null;
        double val = Double.parseDouble(m.group(1));
        String from = m.group(2), to = m.group(3);
        Double out = null;
        if (from.equals("km") && to.startsWith("mi")) out = val * 0.621371;
        else if (from.startsWith("mi") && to.equals("km")) out = val * 1.60934;
        else if (from.equals("m") && to.equals("ft")) out = val * 3.28084;
        else if (from.equals("ft") && to.equals("m")) out = val / 3.28084;
        else if (from.equals("cm") && to.equals("in")) out = val / 2.54;
        else if (from.equals("in") && to.equals("cm")) out = val * 2.54;
        else if (from.equals("kg") && to.startsWith("lb")) out = val * 2.20462;
        else if (from.startsWith("lb") && to.equals("kg")) out = val / 2.20462;
        else if (from.equals("kg") && to.equals("g")) out = val * 1000.0;
        else if (from.equals("g") && to.equals("kg")) out = val / 1000.0;
        else if (from.equals("c") && to.equals("f")) out = val * 9.0 / 5.0 + 32.0;
        else if (from.equals("f") && to.equals("c")) out = (val - 32.0) * 5.0 / 9.0;
        if (out == null) return null;
        lastNumber = out;
        res.intent = "UNIT_CONVERT"; res.confidence = 99;
        res.add("CONV", formatNum(val) + " " + from.toUpperCase(Locale.US) + " → " + formatNum(out) + " " + to.toUpperCase(Locale.US), "ok");
        res.speech = formatNum(val) + " " + from + " is " + formatNum(out) + " " + to;
        return res;
    }

    private Response tryHandleUtilities(Response res, String low, int rank, String cs) {
        if (matchesAny(low, "what time", "current time", "time now", "time")) {
            String t = new SimpleDateFormat(prefs.is24Hour() ? "HH:mm:ss" : "hh:mm a", Locale.US).format(new Date());
            res.intent = "TIME_QUERY"; res.confidence = 99;
            res.add("CLK", "Local time: " + t, "primary");
            res.speech = "It is currently " + new SimpleDateFormat("h:mm a", Locale.US).format(new Date()) + ", " + cs + ".";
            return res;
        }
        if (matchesAny(low, "what day", "today's date", "date today", "date")) {
            String d = new SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.US).format(new Date());
            res.intent = "DATE_QUERY"; res.confidence = 99;
            res.add("CLK", d, "primary");
            res.speech = "Today is " + d + ".";
            return res;
        }
        if (low.contains("flip") && low.contains("coin")) {
            String side = rng.nextBoolean() ? "HEADS" : "TAILS";
            res.intent = "RANDOM_COIN"; res.confidence = 99;
            res.add("SIM", "Quantum coin toss → " + side, "accent");
            res.speech = side;
            return res;
        }
        if (low.contains("dice") || low.contains("roll")) {
            int d = 1 + rng.nextInt(6);
            res.intent = "RANDOM_DICE"; res.confidence = 99;
            res.add("SIM", "Dice telemetry → [" + d + "]", "accent");
            res.speech = "You rolled a " + d;
            return res;
        }
        if (rank >= 3 && low.contains("password")) {
            String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) sb.append(chars.charAt(rng.nextInt(chars.length())));
            res.intent = "GEN_PASSWORD"; res.confidence = 98;
            res.add("SEC", "16-char key: " + sb, "ok");
            res.speech = "Strong password generated on screen.";
            return res;
        }
        if (rank >= 3 && (low.contains("stark fact") || low.contains("quote") || low.contains("motivate"))) {
            String[] facts = {
                "\"Sometimes you gotta run before you can walk.\" — Tony Stark",
                "\"I am Iron Man.\" — Stark Industries Final Protocol",
                "Arc Reactor Mk-VII theoretical output: 8 gigajoules per second.",
                "\"No amount of money ever bought a second of time.\" — Howard Stark",
                "Focus mode optimal: eliminate distractions, execute one priority at a time."
            };
            String f = facts[rng.nextInt(facts.length)];
            res.intent = "STARK_LORE"; res.confidence = 95;
            res.add("DB", f, "accent");
            res.speech = f;
            return res;
        }
        return null;
    }

    private AppEntry findFuzzyApp(String query, boolean fuzzy) {
        if (query == null || query.trim().length() < 2) return null;
        AppEntry exact = app.apps.findBestMatch(query);
        if (exact != null || !fuzzy) return exact;
        String q = query.trim().toLowerCase(Locale.US);
        AppEntry best = null;
        int bestDist = 3; // tolerate up to 2 typos
        for (AppEntry e : app.apps.getVisibleApps(true)) {
            String lbl = e.displayLabel.toLowerCase(Locale.US);
            int d = levenshtein(q, lbl);
            if (d < bestDist && d <= Math.max(1, lbl.length() / 3)) {
                bestDist = d;
                best = e;
            }
            for (String token : lbl.split("\\s+")) {
                int td = levenshtein(q, token);
                if (td < bestDist && td <= Math.max(1, token.length() / 3)) {
                    bestDist = td;
                    best = e;
                }
            }
        }
        return best;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] tmp = prev; prev = curr; curr = tmp;
        }
        return prev[b.length()];
    }

    private boolean matchesAny(String text, String... keys) {
        for (String k : keys) if (text.contains(k)) return true;
        return false;
    }

    private Response saveSpeech(Response res) {
        if (res.speech != null) lastSpeech = res.speech;
        return res;
    }

    private static String formatNum(double val) {
        if (val == Math.floor(val) && !Double.isInfinite(val)) {
            return String.format(Locale.US, "%.0f", val);
        }
        String s = String.format(Locale.US, "%.3f", val);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
