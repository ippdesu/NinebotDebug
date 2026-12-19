package com.reawork.tftpatcher;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

public final class SettingsActivity extends Activity {
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(AppUi.BG);
        getWindow().setNavigationBarColor(AppUi.BG);

        LinearLayout root = AppUi.column(this);
        root.setBackgroundColor(AppUi.BG);
        root.setPadding(dp(24), dp(16), dp(24), dp(24));
        root.addView(header("设置"), full(56));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = AppUi.column(this);
        body.setPadding(0, dp(28), 0, dp(24));

        LinearLayout identity = AppUi.card(this);
        identity.setGravity(Gravity.CENTER_VERTICAL);
        identity.setOrientation(LinearLayout.HORIZONTAL);
        identity.setPadding(dp(20), dp(24), dp(20), dp(24));
        ImageView mark = new ImageView(this);
        mark.setImageResource(R.drawable.app_icon_eye);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        identity.addView(mark, new LinearLayout.LayoutParams(dp(58), dp(58)));
        LinearLayout identityText = AppUi.column(this);
        identityText.setPadding(dp(16), 0, 0, 0);
        TextView appName = AppUi.text(this, getString(R.string.app_name), 21, AppUi.TEXT);
        appName.setTypeface(null, Typeface.BOLD);
        appName.setSingleLine(true);
        appName.setAutoSizeTextTypeUniformWithConfiguration(12, 21, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        identityText.addView(appName);
        TextView version = AppUi.text(this, "版本 " + BuildConfig.VERSION_NAME, 13, AppUi.MUTED);
        LinearLayout.LayoutParams versionParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionParams.topMargin = dp(6);
        identityText.addView(version, versionParams);
        identity.addView(identityText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        body.addView(identity, full(ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView section = AppUi.text(this, "关于应用", 12, AppUi.MUTED);
        section.setPadding(dp(2), dp(32), 0, dp(12));
        body.addView(section);
        LinearLayout group = AppUi.card(this);
        group.setPadding(dp(16), dp(4), dp(16), dp(4));
        group.addView(option("people", "贡献人员", this::openContributors), full(68));
        group.addView(AppUi.divider(this), full(1));
        LinearLayout details = AppUi.column(this);
        details.setPadding(dp(42), 0, dp(8), dp(18));
        details.setVisibility(View.GONE);
        TextView aboutText = AppUi.text(this, "基于 ReaWork / EVWD1337 NinebotDebug (MIT License) 衍生定制\n" + getString(R.string.app_name) + " " + BuildConfig.VERSION_NAME + "\n本定制版非上游官方发布，亦非九号官方软件", 13, AppUi.MUTED);
        aboutText.setLineSpacing(dp(6), 1f);
        details.addView(aboutText);
        group.addView(option("info", "关于", () -> {
            AppMotion.toggleExpansion(details);
        }), full(68));
        group.addView(details);
        body.addView(group);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        TextView footer = AppUi.text(this, getString(R.string.app_name), 11, AppUi.MUTED);
        footer.setGravity(Gravity.CENTER);
        footer.setAlpha(.55f);
        root.addView(footer, full(32));
        setContentView(root);
    }

    private LinearLayout header(String title) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        UiIconView back = new UiIconView(this, "back", AppUi.TEXT);
        back.setPadding(dp(12), dp(12), dp(12), dp(12));
        back.setBackground(AppUi.shape(this, AppUi.SURFACE, 0, 16));
        back.setContentDescription("返回");
        back.setOnClickListener(view -> finish());
        row.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView label = AppUi.text(this, title, 24, AppUi.TEXT);
        label.setTypeface(null, Typeface.BOLD);
        label.setPadding(dp(16), 0, 0, 0);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return row;
    }

    private LinearLayout option(String icon, String label, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(AppUi.shape(this, AppUi.SURFACE, 0, 14));
        row.setClickable(true);
        row.setFocusable(true);
        row.setContentDescription(label);
        AppMotion.pressFeedback(row);
        UiIconView symbol = new UiIconView(this, icon, AppUi.ACCENT);
        symbol.setPadding(dp(4), dp(4), dp(4), dp(4));
        row.addView(symbol, new LinearLayout.LayoutParams(dp(28), dp(28)));
        TextView name = AppUi.text(this, label, 16, AppUi.TEXT);
        name.setPadding(dp(14), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(new UiIconView(this, "chevron", AppUi.MUTED), new LinearLayout.LayoutParams(dp(20), dp(20)));
        row.setOnClickListener(view -> action.run());
        return row;
    }

    private void openContributors() {
        startActivity(new Intent(this, ContributorsActivity.class));
        overridePendingTransition(R.anim.settings_page_enter, R.anim.settings_page_exit);
    }
    @Override public void finish() {
        super.finish();
        overridePendingTransition(R.anim.settings_page_back_enter, R.anim.settings_page_back_exit);
    }
    private LinearLayout.LayoutParams full(int height) {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height < 0 ? height : dp(height));
    }
    private int dp(int value) { return AppUi.dp(this, value); }
}
