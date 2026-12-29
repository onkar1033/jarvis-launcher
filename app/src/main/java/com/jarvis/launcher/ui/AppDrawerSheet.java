package com.jarvis.launcher.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.jarvis.launcher.JarvisApp;
import com.jarvis.launcher.core.LauncherPrefs;
import com.jarvis.launcher.core.SystemActions;
import com.jarvis.launcher.core.ThemePreset;
import com.jarvis.launcher.data.AppEntry;
import com.jarvis.launcher.fx.HudFrameDrawable;
import com.jarvis.launcher.fx.HudIconView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppDrawerSheet extends LinearLayout {
    public interface Host {
        void onClose();
        void onDataChanged();
        void onRequestCustomize();
    }

    private final JarvisApp app;
    private final LauncherPrefs prefs;
    private final Host host;
    private final EditText searchInput;
    private final LinearLayout listContainer;
    private final LinearLayout catStrip;
    private String selectedCat = "ALL";

    public AppDrawerSheet(Context ctx, JarvisApp app, Host host) {
        super(ctx);
        this.app = app;
        this.prefs = app.prefs;
        this.host = host;

        setOrientation(LinearLayout.VERTICAL);
        setClickable(true);
        setBackgroundColor(ThemePreset.withAlphaFloat(prefs.getBaseBgColor(), 0.90f));
        setPadding(UiUtils.dp(ctx, 14), UiUtils.dp(ctx, 18), UiUtils.dp(ctx, 14), UiUtils.dp(ctx, 12));

        int primary = prefs.getPrimaryColor();

        // Top bar
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = UiUtils.label(ctx, prefs, "// APP MATRIX", 14f, primary, true);
        title.setLetterSpacing(0.10f);
        top.addView(title, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView cfg = UiUtils.hudButton(ctx, prefs, "STYLE", false, v -> host.onRequestCustomize());
        LayoutParams cfglp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cfglp.rightMargin = UiUtils.dp(ctx, 6);
        top.addView(cfg, cfglp);

        top.addView(UiUtils.hudButton(ctx, prefs, "BACK", false, v -> {
            app.sound.playTick();
            host.onClose();
        }));
        addView(top);

        // Search bar
        LinearLayout searchWrap = new LinearLayout(ctx);
        searchWrap.setOrientation(LinearLayout.HORIZONTAL);
        searchWrap.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.setBackground(new HudFrameDrawable(
            ThemePreset.withAlphaFloat(0xFF000000, 0.52f),
            ThemePreset.withAlphaFloat(primary, 0.72f),
            UiUtils.dp(ctx, 1.1f), UiUtils.dp(ctx, 6), true
        ));
        searchWrap.setPadding(UiUtils.dp(ctx, 10), UiUtils.dp(ctx, 5), UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 5));
        LayoutParams swlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swlp.topMargin = UiUtils.dp(ctx, 10);
        swlp.bottomMargin = UiUtils.dp(ctx, 8);

        searchWrap.addView(UiUtils.label(ctx, prefs, "⌕ ", 14f, primary, true));
        searchInput = new EditText(ctx);
        searchInput.setHint("Scan apps or categories...");
        searchInput.setHintTextColor(prefs.getMutedColor());
        searchInput.setTextColor(Color.WHITE);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        searchInput.setTypeface(prefs.getTypeface(false));
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setSingleLine(true);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderApps(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        searchWrap.addView(searchInput, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        searchWrap.addView(UiUtils.chip(ctx, prefs, "CLR", false, v -> searchInput.setText("")));
        addView(searchWrap, swlp);

        // Categories strip (always shown in CATEGORIES mode or helpful filter)
        HorizontalScrollView catScroll = new HorizontalScrollView(ctx);
        catScroll.setHorizontalScrollBarEnabled(false);
        catStrip = new LinearLayout(ctx);
        catStrip.setOrientation(LinearLayout.HORIZONTAL);
        catScroll.addView(catStrip);
        LayoutParams cslp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cslp.bottomMargin = UiUtils.dp(ctx, 8);
        addView(catScroll, cslp);

        // Main scrolling app matrix
        ScrollView sv = new ScrollView(ctx);
        sv.setVerticalScrollBarEnabled(false);
        listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setPadding(0, UiUtils.dp(ctx, 2), 0, UiUtils.dp(ctx, 24));
        sv.addView(listContainer);
        addView(sv, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        renderCategories();
        renderApps();
    }

    private void renderCategories() {
        catStrip.removeAllViews();
        boolean showHidden = prefs.isShowHiddenApps();
        List<String> cats = app.apps.getCategories(showHidden);
        for (final String cat : cats) {
            boolean active = cat.equals(selectedCat);
            TextView c = UiUtils.chip(getContext(), prefs, cat, active, v -> {
                app.sound.playTick();
                selectedCat = cat;
                renderCategories();
                renderApps();
            });
            LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = UiUtils.dp(getContext(), 6);
            catStrip.addView(c, lp);
        }
    }

    public void renderApps() {
        listContainer.removeAllViews();
        Context ctx = getContext();
        String query = searchInput.getText().toString().trim().toLowerCase(Locale.US);
        boolean includeHidden = prefs.isShowHiddenApps();
        List<AppEntry> all = app.apps.getVisibleApps(includeHidden);

        // Filter
        List<AppEntry> filtered = new ArrayList<>();
        for (AppEntry e : all) {
            if (!"ALL".equals(selectedCat) && !selectedCat.equals(e.category)) continue;
            if (!query.isEmpty()) {
                String haystack = (e.displayLabel + " " + e.originalLabel + " " + e.category + " " + e.packageName)
                    .toLowerCase(Locale.US);
                if (!haystack.contains(query)) continue;
            }
            filtered.add(e);
        }

        // Recents strip if no query & ALL selected
        if (query.isEmpty() && "ALL".equals(selectedCat)) {
            List<AppEntry> recents = app.apps.getRecentApps(Math.min(5, prefs.getDrawerColumns()));
            if (!recents.isEmpty()) {
                TextView rHdr = UiUtils.label(ctx, prefs, "// RECENT EXECUTIONS", 10.5f, prefs.getMutedColor(), true);
                rHdr.setPadding(0, 0, 0, UiUtils.dp(ctx, 6));
                listContainer.addView(rHdr);
                listContainer.addView(buildGridRow(recents, Math.max(4, prefs.getDrawerColumns())));
                listContainer.addView(UiUtils.divider(ctx, prefs));
            }
        }

        TextView countHdr = UiUtils.label(ctx, prefs,
            "// " + filtered.size() + " MODULES INDEXED  (HOLD ANY APP TO EDIT)", 10f, prefs.getMutedColor(), false);
        countHdr.setPadding(0, 0, 0, UiUtils.dp(ctx, 8));
        listContainer.addView(countHdr);

        if (filtered.isEmpty()) {
            TextView empty = UiUtils.label(ctx, prefs, "NO MATCHING MODULES FOUND", 12.5f, prefs.getMutedColor(), true);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, UiUtils.dp(ctx, 32), 0, UiUtils.dp(ctx, 32));
            listContainer.addView(empty);
            return;
        }

        String layoutMode = prefs.getDrawerLayout();
        if ("LIST".equals(layoutMode)) {
            for (AppEntry e : filtered) listContainer.addView(buildListRow(e));
        } else {
            int cols = prefs.getDrawerColumns();
            for (int i = 0; i < filtered.size(); i += cols) {
                int end = Math.min(filtered.size(), i + cols);
                listContainer.addView(buildGridRow(filtered.subList(i, end), cols));
            }
        }
    }

    private View buildGridRow(List<AppEntry> chunk, int cols) {
        Context ctx = getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LayoutParams rlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = UiUtils.dp(ctx, 10);
        row.setLayoutParams(rlp);

        for (int i = 0; i < cols; i++) {
            if (i < chunk.size()) {
                row.addView(buildAppTile(chunk.get(i)),
                    new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            } else {
                row.addView(new View(ctx), new LayoutParams(0, UiUtils.dp(ctx, 1), 1f));
            }
        }
        return row;
    }

    private View buildAppTile(final AppEntry entry) {
        Context ctx = getContext();
        LinearLayout cell = new LinearLayout(ctx);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(UiUtils.dp(ctx, 3), UiUtils.dp(ctx, 4), UiUtils.dp(ctx, 3), UiUtils.dp(ctx, 4));

        int iconPx = UiUtils.dp(ctx, prefs.getIconSizeDp());
        HudIconView iv = new HudIconView(ctx, prefs);
        iv.setApp(entry);
        cell.addView(iv, new LayoutParams(iconPx, iconPx));

        if (prefs.isShowAppLabels()) {
            String txt = prefs.isUppercaseLabels() ? entry.displayLabel.toUpperCase(Locale.US) : entry.displayLabel;
            if (entry.isHidden) txt = "⊘ " + txt;
            TextView tv = UiUtils.label(ctx, prefs, txt, prefs.getLabelSizeSp(),
                entry.isFavorite ? prefs.getPrimaryColor() : prefs.getTextColor(), entry.isFavorite);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LayoutParams tlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.topMargin = UiUtils.dp(ctx, 4);
            cell.addView(tv, tlp);
        }

        cell.setOnClickListener(v -> {
            app.sound.haptic(v, false);
            app.sound.playOpen();
            app.apps.launch(entry);
            host.onClose();
        });
        cell.setOnLongClickListener(v -> {
            app.sound.haptic(v, true);
            showAppOptions(entry);
            return true;
        });
        return cell;
    }

    private View buildListRow(final AppEntry entry) {
        Context ctx = getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(UiUtils.dp(ctx, 10), UiUtils.dp(ctx, 8), UiUtils.dp(ctx, 10), UiUtils.dp(ctx, 8));
        row.setBackground(new HudFrameDrawable(
            ThemePreset.withAlphaFloat(0xFF000000, 0.35f),
            ThemePreset.withAlphaFloat(entry.isFavorite ? prefs.getPrimaryColor() : prefs.getSecondaryColor(), 0.4f),
            UiUtils.dp(ctx, 1), UiUtils.dp(ctx, 5), entry.isFavorite
        ));
        LayoutParams rlp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = UiUtils.dp(ctx, 6);
        row.setLayoutParams(rlp);

        int iconPx = UiUtils.dp(ctx, Math.min(40, prefs.getIconSizeDp()));
        HudIconView iv = new HudIconView(ctx, prefs);
        iv.setApp(entry);
        LayoutParams ilp = new LayoutParams(iconPx, iconPx);
        ilp.rightMargin = UiUtils.dp(ctx, 12);
        row.addView(iv, ilp);

        LinearLayout meta = new LinearLayout(ctx);
        meta.setOrientation(LinearLayout.VERTICAL);
        String txt = prefs.isUppercaseLabels() ? entry.displayLabel.toUpperCase(Locale.US) : entry.displayLabel;
        meta.addView(UiUtils.label(ctx, prefs, txt, prefs.getLabelSizeSp() + 1.5f,
            entry.isFavorite ? prefs.getPrimaryColor() : prefs.getTextColor(), true));
        String sub = entry.category + (entry.isFavorite ? " • PINNED" : "") + (entry.isHidden ? " • HIDDEN" : "");
        meta.addView(UiUtils.label(ctx, prefs, sub, 9.5f, prefs.getMutedColor(), false));
        row.addView(meta, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        row.addView(UiUtils.label(ctx, prefs, "▸", 14f, prefs.getPrimaryColor(), true));
        row.setOnClickListener(v -> {
            app.sound.haptic(v, false);
            app.sound.playOpen();
            app.apps.launch(entry);
            host.onClose();
        });
        row.setOnLongClickListener(v -> {
            app.sound.haptic(v, true);
            showAppOptions(entry);
            return true;
        });
        return row;
    }

    private void showAppOptions(final AppEntry entry) {
        final String[] options = new String[] {
            entry.isFavorite ? "Unpin from Home Dock" : "Pin to Home Dock",
            "Rename App (Custom HUD Alias)",
            "Set Category / Folder",
            entry.isHidden ? "Unhide App" : "Hide App",
            "App Info",
            "Uninstall"
        };
        new AlertDialog.Builder(getContext())
            .setTitle(entry.displayLabel)
            .setItems(options, (d, which) -> {
                if (which == 0) {
                    prefs.toggleFavorite(entry.packageName);
                    app.apps.syncFlags();
                    renderApps();
                    host.onDataChanged();
                    Toast.makeText(getContext(),
                        entry.isFavorite ? "Pinned to Home Dock" : "Removed from Home Dock", Toast.LENGTH_SHORT).show();
                } else if (which == 1) {
                    promptRename(entry);
                } else if (which == 2) {
                    promptCategory(entry);
                } else if (which == 3) {
                    prefs.toggleHidden(entry.packageName);
                    app.apps.syncFlags();
                    renderApps();
                    host.onDataChanged();
                } else if (which == 4) {
                    SystemActions.openAppInfo(getContext(), entry.packageName);
                } else if (which == 5) {
                    SystemActions.uninstallApp(getContext(), entry.packageName);
                }
            })
            .show();
    }

    private void promptRename(final AppEntry entry) {
        final EditText et = new EditText(getContext());
        et.setText(entry.displayLabel);
        et.setHint(entry.originalLabel);
        new AlertDialog.Builder(getContext())
            .setTitle("Rename " + entry.originalLabel)
            .setView(et)
            .setPositiveButton("Save", (d, w) -> {
                prefs.setCustomLabel(entry.packageName, et.getText().toString());
                app.apps.syncFlags();
                renderApps();
                host.onDataChanged();
            })
            .setNeutralButton("Reset", (d, w) -> {
                prefs.setCustomLabel(entry.packageName, "");
                app.apps.syncFlags();
                renderApps();
                host.onDataChanged();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void promptCategory(final AppEntry entry) {
        final String[] cats = { "COMMS", "MEDIA", "WORK", "NAV", "FINANCE", "GAMES", "SYSTEM", "APPS", "STARK" };
        new AlertDialog.Builder(getContext())
            .setTitle("Assign Category")
            .setItems(cats, (d, w) -> {
                prefs.setCustomCategory(entry.packageName, cats[w]);
                app.apps.syncFlags();
                renderCategories();
                renderApps();
                host.onDataChanged();
            })
            .show();
    }
}
