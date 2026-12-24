package com.fiscaloracle.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/** One appearance for all placed widgets. Receipt data is never changed by these controls. */
enum WidgetAppearance {
    CLASSIC(R.string.widget_classic, 0xFF19443B, 0xFFFFFFFF, 0xFFB9F9EC),
    GRAPHITE(R.string.widget_graphite, 0xFF34333B, 0xFFFFFFFF, 0xFFFFFFFF),
    IVORY(R.string.widget_ivory, 0xFFFFF8E8, 0xFF332B21, 0xFFFFEBC1),
    LAVENDER(R.string.widget_lavender, 0xFFDFD2FA, 0xFF372650, 0xFFE7D9FF);

    static final String COLOR = "widget_color";
    static final String OPACITY = "widget_opacity";
    private static final int STEP = 25;
    private static final int GOLD = 0xFFFFD677;
    private final int label, shell, ink, highlight;

    WidgetAppearance(int label, int shell, int ink, int highlight) {
        this.label = label;
        this.shell = shell;
        this.ink = ink;
        this.highlight = highlight;
    }

    static Context localized(Context context, AppLanguage language) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(new Locale(language.code));
        return context.createConfigurationContext(config);
    }

    private static WidgetAppearance selected(SharedPreferences prefs) {
        String name = prefs.getString(COLOR, CLASSIC.name());
        for (WidgetAppearance color : values()) if (color.name().equals(name)) return color;
        return CLASSIC;
    }

    private static int opacity(SharedPreferences prefs) {
        int percent = prefs.getInt(OPACITY, 100);
        return percent >= 0 && percent <= 100 && percent % STEP == 0 ? percent : 100;
    }

    static void apply(RemoteViews widget, SharedPreferences prefs, boolean header) {
        WidgetAppearance color = selected(prefs);
        int opacity = opacity(prefs);
        // SRC_ATOP with a transparent tint restores the original emerald gradient on reuse.
        widget.setInt(R.id.widget_shell, "setColorFilter", color == CLASSIC ? 0 : color.shell);
        widget.setInt(R.id.widget_shell, "setImageAlpha", Math.round(opacity * 2.55f));
        // Use just one background layer when translucent. The paper and date tag must not
        // obscure the wallpaper or reduce the opacity of the text itself.
        boolean paper = header && color == CLASSIC && opacity == 100;
        int foreground = opacity < 50 ? color.highlight : color.ink;
        int accent = paper ? 0xFF7AE3CE : foreground;
        widget.setInt(R.id.widget_shortcut, "setColorFilter", foreground);
        widget.setInt(R.id.widget_logo, "setColorFilter", accent);
        widget.setTextColor(R.id.widget_title, foreground);
        widget.setViewVisibility(R.id.widget_tear, paper ? View.VISIBLE : View.GONE);
        widget.setInt(R.id.widget_date, "setBackgroundResource", paper ? R.drawable.widget_date_tag : 0);
        widget.setTextColor(R.id.widget_date, paper ? 0xFF142D2B : foreground);
        widget.setInt(R.id.widget_prediction, "setBackgroundResource", paper ? R.drawable.widget_paper : 0);
        widget.setTextColor(R.id.widget_prediction, paper ? 0xFF182D29 : foreground);
    }

    static void addSettings(LinearLayout panel, SharedPreferences prefs) {
        Context context = panel.getContext();
        Context strings = localized(context, AppLanguage.selected(prefs));
        FrameLayout preview = new FrameLayout(context);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 120));
        size.topMargin = dp(context, 10);
        panel.addView(preview, size);

        TextView colorLabel = label(panel);
        LinearLayout swatches = new LinearLayout(context);
        panel.addView(swatches);
        TextView opacityLabel = label(panel);
        SeekBar slider = new SeekBar(context);
        slider.setMax(100 / STEP);
        slider.setProgress(opacity(prefs) / STEP);
        slider.setThumbTintList(ColorStateList.valueOf(GOLD));
        slider.setProgressTintList(ColorStateList.valueOf(GOLD));
        panel.addView(slider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 48)));
        label(panel).setText(strings.getString(R.string.widget_resize));

        Runnable render = () -> {
            WidgetAppearance current = selected(prefs);
            colorLabel.setText(strings.getString(R.string.widget_color, strings.getString(current.label)));
            opacityLabel.setText(strings.getString(R.string.widget_opacity, opacity(prefs)));
            slider.setContentDescription(opacityLabel.getText());
            for (int i = 0; i < swatches.getChildCount(); i++) {
                Button swatch = (Button) swatches.getChildAt(i);
                boolean active = swatch.getTag() == current;
                swatch.setSelected(active);
                swatch.setText(active ? "✓" : "");
                ((GradientDrawable) swatch.getBackground()).setStroke(dp(context, active ? 3 : 1),
                        active ? GOLD : 0xFF817D77);
            }
            RemoteViews views = DailyWidget.views(context, prefs, ReceiptArchiveStore.todayKey());
            if (preview.getChildCount() == 0) preview.addView(views.apply(context, preview));
            else views.reapply(context, preview.getChildAt(0));
            View sample = preview.getChildAt(0);
            sample.setOnClickListener(null);
            sample.setClickable(false);
        };
        for (WidgetAppearance color : values()) {
            Button swatch = new Button(context);
            swatch.setTag(color);
            swatch.setContentDescription(strings.getString(color.label));
            swatch.setTextColor(color.ink);
            swatch.setTextSize(20);
            swatch.setPadding(0, 0, 0, 0);
            GradientDrawable fill = new GradientDrawable();
            fill.setColor(color.shell);
            fill.setCornerRadius(dp(context, 12));
            swatch.setBackgroundTintList(null);
            swatch.setBackground(fill);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(context, 48), 1);
            params.setMargins(dp(context, 2), dp(context, 6), dp(context, 2), 0);
            swatches.addView(swatch, params);
            swatch.setOnClickListener(v -> {
                if (color == selected(prefs)) return;
                prefs.edit().putString(COLOR, color.name()).apply();
                render.run();
                DailyWidget.refresh(context);
            });
        }
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int step, boolean fromUser) {
                if (!fromUser) return;
                prefs.edit().putInt(OPACITY, step * STEP).apply();
                render.run();
                DailyWidget.refresh(context);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        render.run();
    }

    private static TextView label(LinearLayout panel) {
        TextView label = new TextView(panel.getContext());
        label.setTypeface(Typeface.MONOSPACE);
        label.setTextColor(0xFFC4BEB2);
        label.setTextSize(12);
        label.setPadding(0, dp(panel.getContext(), 6), 0, 0);
        panel.addView(label);
        return label;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
