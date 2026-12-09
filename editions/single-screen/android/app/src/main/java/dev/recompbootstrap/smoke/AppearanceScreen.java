package dev.recompbootstrap.smoke;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

/** App-owned appearance controls. These preferences never enter the game's SettingsStore. */
final class AppearanceScreen implements Screen {
    private static final String PREFS = "fivepocket_appearance";
    private static final String THEME = "theme";
    private static final String COLORFUL = "colorful";
    private static final String CONTRAST = "contrast";
    private static final String BLUR = "blur";
    private static final String BRIGHTNESS = "brightness";

    private final ScreenHost host;
    private final LauncherScreen owner;
    private android.content.SharedPreferences prefs;
    private LinearLayout root;
    private TextView contrastValue, blurValue, brightnessValue;

    AppearanceScreen(ScreenHost host, LauncherScreen owner) {
        this.host = host;
        this.owner = owner;
        prefs = host.activity().getSharedPreferences(PREFS, Activity.MODE_PRIVATE);
    }

    @Override public View createView(ScreenHost ignored) {
        Activity activity = host.activity();
        ScrollView scroll = new ScrollView(activity);
        root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        scroll.setFillViewport(true);
        scroll.addView(root);
        buildControls(activity);
        apply();
        return scroll;
    }

    private void buildControls(Activity activity) {
        int theme = prefs.getInt(THEME, 0);
        addTitle("App Appearance");
        addText("These settings change the FivePocket app interface only. Game graphics and game data are unchanged.");
        addLabel("Appearance");
        Spinner themes = new Spinner(activity);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(activity, android.R.layout.simple_spinner_item,
                new String[] {"System", "Dark", "Bright"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        themes.setAdapter(adapter);
        themes.setSelection(Math.max(0, Math.min(2, theme)));
        root.addView(themes, matchWrap());
        themes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                prefs.edit().putInt(THEME, position).apply();
                apply();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        CheckBox colorful = new CheckBox(activity);
        colorful.setText("Colorful colors");
        colorful.setTextColor(textColor());
        colorful.setChecked(prefs.getBoolean(COLORFUL, false));
        root.addView(colorful, matchWrap());
        colorful.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean(COLORFUL, checked).apply();
            apply();
        });

        addLabel("Contrast");
        contrastValue = addValue(prefs.getInt(CONTRAST, 50) + "%");
        addSeekBar(prefs.getInt(CONTRAST, 50), 100, value -> {
            prefs.edit().putInt(CONTRAST, value).apply();
            contrastValue.setText(value + "%");
            apply();
        });

        addLabel("Blur");
        blurValue = addValue(prefs.getInt(BLUR, 0) == 0 ? "Off" : prefs.getInt(BLUR, 0) + " / 10");
        addSeekBar(prefs.getInt(BLUR, 0), 10, value -> {
            prefs.edit().putInt(BLUR, value).apply();
            blurValue.setText(value == 0 ? "Off" : value + " / 10");
            apply();
        });

        addLabel("App brightness");
        brightnessValue = addValue(brightnessLabel(prefs.getInt(BRIGHTNESS, 0)));
        addSeekBar(prefs.getInt(BRIGHTNESS, 0), 100, value -> {
            prefs.edit().putInt(BRIGHTNESS, value).apply();
            brightnessValue.setText(brightnessLabel(value));
            apply();
        });

        addText("Vibration is already available under Settings > Performance > Vibration.");
        android.widget.Button reset = new android.widget.Button(activity);
        reset.setText("Reset appearance");
        root.addView(reset, matchWrap());
        reset.setOnClickListener(v -> {
            prefs.edit().clear().apply();
            rebuild();
        });
        android.widget.Button back = new android.widget.Button(activity);
        back.setText("Back");
        root.addView(back, matchWrap());
        back.setOnClickListener(v -> host.pop());
    }

    private interface Change { void changed(int value); }

    private void addSeekBar(int value, int max, Change change) {
        SeekBar bar = new SeekBar(host.activity());
        bar.setMax(max);
        bar.setProgress(Math.max(0, Math.min(max, value)));
        root.addView(bar, matchWrap());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek, int progress, boolean fromUser) {
                if (fromUser) change.changed(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seek) { }
            @Override public void onStopTrackingTouch(SeekBar seek) { }
        });
    }

    private void rebuild() {
        root.removeAllViews();
        buildControls(host.activity());
        apply();
    }

    private void apply() {
        if (root == null) return;
        int theme = prefs.getInt(THEME, 0);
        boolean bright = theme == 2 || (theme == 0
                && (host.activity().getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) != android.content.res.Configuration.UI_MODE_NIGHT_YES);
        root.setBackgroundColor(bright ? Color.rgb(245, 247, 250) : Color.rgb(18, 23, 31));
        android.view.Window window = host.activity().getWindow();
        window.setStatusBarColor(bright ? Color.rgb(245, 247, 250) : Color.rgb(18, 23, 31));
        window.setNavigationBarColor(bright ? Color.rgb(245, 247, 250) : Color.rgb(18, 23, 31));
        int flags = window.getDecorView().getSystemUiVisibility();
        int lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        window.getDecorView().setSystemUiVisibility(bright ? flags | lightFlags : flags & ~lightFlags);
        int color = bright ? Color.rgb(25, 31, 42) : Color.WHITE;
        setTextColors(root, color);
        owner.applyAppearance(bright, prefs.getBoolean(COLORFUL, false), prefs.getInt(CONTRAST, 50), prefs.getInt(BLUR, 0));
        WindowManager.LayoutParams lp = host.activity().getWindow().getAttributes();
        int brightness = prefs.getInt(BRIGHTNESS, 0);\n        lp.screenBrightness = brightness == 0 ? -1f : Math.max(0.30f, Math.min(1f, brightness / 100f));
        host.activity().getWindow().setAttributes(lp);
    }

    private void setTextColors(LinearLayout layout, int color) {
        for (int i = 0; i < layout.getChildCount(); i++) {
            View child = layout.getChildAt(i);
            if (child instanceof TextView) ((TextView) child).setTextColor(color);
        }
    }

    private static String brightnessLabel(int value) {
        return value == 0 ? "System default" : value + "%";
    }

    private int textColor() {
        int theme = prefs.getInt(THEME, 0);
        boolean bright = theme == 2 || (theme == 0
                && (host.activity().getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK) != android.content.res.Configuration.UI_MODE_NIGHT_YES);
        return bright ? Color.rgb(25, 31, 42) : Color.WHITE;
    }

    private void addTitle(String text) {
        TextView view = new TextView(host.activity());
        view.setText(text);
        view.setTextSize(25);
        view.setTextColor(textColor());
        root.addView(view, matchWrap());
    }

    private void addLabel(String text) {
        TextView view = new TextView(host.activity());
        view.setText(text);
        view.setTextSize(17);
        view.setTextColor(textColor());
        view.setPadding(0, dp(16), 0, dp(3));
        root.addView(view, matchWrap());
    }

    private TextView addValue(String text) {
        TextView view = new TextView(host.activity());
        view.setText(text);
        view.setTextColor(textColor());
        root.addView(view, matchWrap());
        return view;
    }

    private void addText(String text) {
        TextView view = new TextView(host.activity());
        view.setText(text);
        view.setTextSize(14);
        view.setTextColor(textColor());
        view.setPadding(0, dp(8), 0, dp(8));
        root.addView(view, matchWrap());
    }

    private int dp(int value) {
        return Math.round(value * host.activity().getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    @Override public void onShown() { apply(); }
    @Override public void onHidden() { }
    @Override public boolean onNav(int command, boolean repeat) {
        if (command == NavInput.BACK) { host.pop(); return true; }
        return true;
    }
    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) { }
}
