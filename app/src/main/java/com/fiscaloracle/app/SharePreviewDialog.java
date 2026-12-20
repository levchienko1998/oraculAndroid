package com.fiscaloracle.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** One immutable receipt snapshot. The exact visible bitmap is passed to the exporter. */
final class SharePreviewDialog extends Dialog {
    interface ReceiptRenderer { Bitmap render(); }
    interface Exporter { void share(SharePreviewDialog dialog, Bitmap image, String text); }

    private enum Format {
        RECEIPT("Чек"), SQUARE("Квадрат"), STORY("Сторис");
        final String title;
        Format(String title) { this.title = title; }
    }

    private static final int GROUND = 0xff161615;
    private static final int PANEL = 0xff302f2c;
    private static final int PAPER = 0xfffff8e8;
    private static final int GOLD = 0xffffd368;
    private final AppLanguage ui;
    private final ShareCard card;
    private final String receiptText;
    private final ReceiptRenderer renderer;
    private final Exporter exporter;
    private final Button[] formats = new Button[Format.values().length];
    private Button choose;
    private ImageView preview;
    private TextView dimensions;
    private AlertDialog picker;
    private Format format = Format.RECEIPT;
    private int selectedLine;
    private Bitmap image;
    private String text;

    SharePreviewDialog(Activity activity, AppLanguage ui, ShareCard card, String receiptText,
                       ReceiptRenderer renderer, Exporter exporter) {
        super(activity);
        setOwnerActivity(activity);
        this.ui = ui;
        this.card = card;
        this.receiptText = receiptText;
        this.renderer = renderer;
        this.exporter = exporter;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setBackgroundDrawable(background(GROUND));
        ScrollView scroll = new ScrollView(getContext());
        LinearLayout panel = new LinearLayout(getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(16), dp(14), dp(14));
        scroll.addView(panel, MATCH_PARENT, WRAP_CONTENT);
        TextView title = new TextView(getContext());
        title.setText(ui.text("Предпросмотр"));
        title.setTextColor(PAPER);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setTextSize(17);
        title.setGravity(Gravity.CENTER);
        panel.addView(title, MATCH_PARENT, WRAP_CONTENT);

        LinearLayout tabs = new LinearLayout(getContext());
        panel.addView(tabs, row(14));
        for (Format option : Format.values()) {
            Button tab = button(option.title);
            formats[option.ordinal()] = tab;
            tabs.addView(tab, cell());
            if (option != Format.RECEIPT && card.lines.isEmpty()) {
                tab.setEnabled(false);
                tab.setAlpha(.45f);
            }
            tab.setOnClickListener(view -> {
                if (format == option) return;
                format = option;
                refresh();
            });
        }
        choose = button("Выбрать строку");
        choose.setOnClickListener(view -> showPicker());
        panel.addView(choose, row(8));

        DisplayMetrics screen = getContext().getResources().getDisplayMetrics();
        preview = new ImageView(getContext());
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        panel.addView(preview, MATCH_PARENT, Math.min(dp(480), screen.heightPixels / 2));
        dimensions = new TextView(getContext());
        dimensions.setTextColor(0xffc4beb2);
        dimensions.setTypeface(Typeface.MONOSPACE);
        dimensions.setTextSize(12);
        dimensions.setGravity(Gravity.CENTER);
        dimensions.setPadding(0, 0, 0, dp(12));
        panel.addView(dimensions, MATCH_PARENT, WRAP_CONTENT);

        LinearLayout actions = new LinearLayout(getContext());
        Button close = button("Закрыть");
        close.setOnClickListener(view -> dismiss());
        actions.addView(close, cell());
        Button share = button("Поделиться");
        share.setBackground(background(GOLD));
        share.setTextColor(GROUND);
        share.setOnClickListener(view -> {
            if (!view.isEnabled()) return;
            view.setEnabled(false);
            choose.setEnabled(false);
            for (Button tab : formats) tab.setEnabled(false);
            exporter.share(this, image, text);
        });
        actions.addView(share, cell());
        panel.addView(actions, row(0));
        setContentView(scroll);
        getWindow().setLayout(Math.min(dp(520), screen.widthPixels - dp(24)), WRAP_CONTENT);
        refresh();
    }

    private void refresh() {
        for (Button tab : formats) {
            boolean active = tab == formats[format.ordinal()];
            tab.setSelected(active);
            tab.setBackground(background(active ? GOLD : PANEL));
            tab.setTextColor(active ? GROUND : PAPER);
        }
        if (format == Format.RECEIPT) {
            choose.setVisibility(View.GONE);
            dimensions.setVisibility(View.GONE);
            image = renderer.render();
            text = receiptText;
        } else {
            ShareCard.Line line = card.lines.get(selectedLine);
            choose.setVisibility(card.lines.size() > 1 ? View.VISIBLE : View.GONE);
            choose.setText(line.menuTitle(ui) + "  ▾");
            choose.setContentDescription(ui.text("Выбрать строку") + ": " + line.menuTitle(ui));
            image = ShareCardRenderer.render(card, line, format == Format.STORY);
            text = line.shareText();
            dimensions.setVisibility(View.VISIBLE);
            dimensions.setText(image.getWidth() + " × " + image.getHeight() + " px");
        }
        preview.setImageBitmap(image);
        preview.setContentDescription(text);
    }

    private void showPicker() {
        String[] titles = new String[card.lines.size()];
        for (int i = 0; i < titles.length; i++) titles[i] = card.lines.get(i).menuTitle(ui);
        picker = new AlertDialog.Builder(getContext())
                .setTitle(ui.text("Выбрать строку"))
                .setSingleChoiceItems(titles, selectedLine, (dialog, which) -> {
                    dialog.dismiss();
                    if (selectedLine == which) return;
                    selectedLine = which;
                    refresh();
                })
                .show();
    }

    @Override protected void onStop() {
        if (picker != null) picker.dismiss();
        super.onStop();
    }

    private Button button(String key) {
        Button button = new Button(getContext());
        button.setText(ui.text(key));
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        button.setMinHeight(dp(48));
        button.setPadding(dp(4), dp(6), dp(4), dp(6));
        button.setBackground(background(PANEL));
        button.setTextColor(PAPER);
        return button;
    }

    private GradientDrawable background(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(9));
        return shape;
    }

    private LinearLayout.LayoutParams row(int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(top);
        return params;
    }

    private LinearLayout.LayoutParams cell() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        params.setMargins(dp(2), 0, dp(2), 0);
        return params;
    }

    private int dp(int value) {
        return Math.round(value * getContext().getResources().getDisplayMetrics().density);
    }
}
