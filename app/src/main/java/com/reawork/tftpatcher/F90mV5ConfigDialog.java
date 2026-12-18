package com.reawork.tftpatcher;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** Configures parameterized V5.4 (or stock speed-only) F90M DIS v2.5.11 write. */
final class F90mV5ConfigDialog extends Dialog {
    interface Listener {
        void onConfirm(F90mV5Patcher.Options options);
    }

    private final Switch v54ModeSwitch;
    private final LinearLayout v54ControlsContainer;

    private final Switch nitroSwitch;
    private final LinearLayout nitroThresholdBox;
    private final UiSlider nitroSlider;
    private final TextView nitroEnterValue;
    private final TextView nitroExitValue;
    private final TextView nitroMinus;
    private final TextView nitroPlus;

    private final Switch essSwitch;
    private final LinearLayout essControlsBox;
    private final UiSlider essDecelSlider;
    private final TextView essDecelValue;
    private final TextView essDecelDetail;
    private final TextView essDecelMinus;
    private final TextView essDecelPlus;

    private final UiSlider essSpeedSlider;
    private final TextView essSpeedValue;
    private final TextView essSpeedDetail;
    private final TextView essSpeedMinus;
    private final TextView essSpeedPlus;

    private final TextView nextButton;

    private int nitroEnterAmps = F90mV5Patcher.DEFAULT_NITRO_ENTER_AMPS;
    private int essDecelTenthsMs2 = F90mV5Patcher.DEFAULT_ESS_DECEL_TENTHS_MS2;
    private int essMinSpeedKmh = F90mV5Patcher.DEFAULT_ESS_MIN_SPEED_KMH;

    F90mV5ConfigDialog(Context context, Listener listener) {
        super(context);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = AppUi.column(context);
        root.setBackgroundColor(AppUi.BG);
        root.setPadding(dp(20), dp(10), dp(20), dp(18));

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        UiIconView back = new UiIconView(context, "back", AppUi.TEXT);
        back.setContentDescription("返回固件页");
        back.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        back.setOnClickListener(v -> dismiss());
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(52)));
        TextView title = AppUi.text(context, "F90M 定制固件配置 · v2.5.11", 20, AppUi.TEXT);
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(header);

        ScrollView scroll = new ScrollView(context);
        LinearLayout body = AppUi.column(context);
        body.setPadding(0, dp(10), 0, dp(16));

        // Card 1: Mode selector (V5.4 Suite vs Speed-Only baseline)
        LinearLayout modeCard = AppUi.card(context);
        v54ModeSwitch = makeSwitch(context, "启用 V5.4 定制套件", true);
        modeCard.addView(v54ModeSwitch, new LinearLayout.LayoutParams(-1, -2));
        modeCard.addView(note(context,
                "开启后基于已审计 V5.4 母包写入：可调氮气紫闪 + ESS 急刹同步黄闪 + 停车组合键表显 25 回锁；关闭则刷写原版纯解速固件。"));
        body.addView(modeCard);

        v54ControlsContainer = AppUi.column(context);

        // Card 2: Nitro Purple Blink
        v54ControlsContainer.addView(AppUi.space(context, 12));
        LinearLayout nitroCard = AppUi.card(context);
        nitroSwitch = makeSwitch(context, "氮气紫闪 · 2/3 挡电流触发", true);
        nitroCard.addView(nitroSwitch, new LinearLayout.LayoutParams(-1, -2));
        nitroCard.addView(note(context, "动态续航保持原厂计算；按母线电流 [0x200002E6 + 0x08] 触发，退出阈值为触发值 80%。"));

        nitroThresholdBox = AppUi.column(context);
        nitroThresholdBox.addView(AppUi.space(context, 12));
        nitroThresholdBox.addView(AppUi.divider(context));
        nitroThresholdBox.addView(AppUi.space(context, 12));
        LinearLayout nitroRow = new LinearLayout(context);
        nitroRow.setGravity(Gravity.CENTER_VERTICAL);
        nitroRow.addView(AppUi.text(context, "触发电流阈值", 15, AppUi.TEXT),
                new LinearLayout.LayoutParams(0, -2, 1));
        nitroEnterValue = AppUi.text(context, "", 24, AppUi.ACCENT);
        nitroEnterValue.setTypeface(null, Typeface.BOLD);
        nitroRow.addView(nitroEnterValue);
        nitroThresholdBox.addView(nitroRow);
        nitroThresholdBox.addView(AppUi.space(context, 8));

        LinearLayout nitroCtrl = new LinearLayout(context);
        nitroCtrl.setGravity(Gravity.CENTER_VERTICAL);
        nitroMinus = stepButton(context, "−", "降低 1 A", () -> setNitroAmps(nitroEnterAmps - 1));
        nitroPlus = stepButton(context, "+", "提高 1 A", () -> setNitroAmps(nitroEnterAmps + 1));
        nitroCtrl.addView(nitroMinus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        nitroSlider = new UiSlider(context);
        nitroSlider.setRange(F90mV5Patcher.UI_MIN_NITRO_AMPS, F90mV5Patcher.UI_MAX_NITRO_AMPS);
        nitroSlider.setOnValueChangedListener(v -> setNitroAmps(Math.round(v)));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(46), 1);
        sLp.setMargins(dp(8), 0, dp(8), 0);
        nitroCtrl.addView(nitroSlider, sLp);
        nitroCtrl.addView(nitroPlus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        nitroThresholdBox.addView(nitroCtrl);

        nitroExitValue = AppUi.text(context, "", 13, AppUi.TEXT);
        nitroExitValue.setPadding(0, dp(10), 0, 0);
        nitroThresholdBox.addView(nitroExitValue);
        nitroCard.addView(nitroThresholdBox);
        v54ControlsContainer.addView(nitroCard);

        // Card 3: ESS Emergency Brake
        v54ControlsContainer.addView(AppUi.space(context, 12));
        LinearLayout essCard = AppUi.card(context);
        essSwitch = makeSwitch(context, "ESS 急刹双闪 + 同步侧黄闪", true);
        essCard.addView(essSwitch, new LinearLayout.LayoutParams(-1, -2));
        essCard.addView(note(context, "捏刹（PA6 低有效）或 >5 A 强回收急减速触发 3.85 Hz 双闪与两侧琥珀黄闪；SIT 纯红告警优先。"));

        essControlsBox = AppUi.column(context);
        essControlsBox.addView(AppUi.space(context, 12));
        essControlsBox.addView(AppUi.divider(context));
        essControlsBox.addView(AppUi.space(context, 12));

        LinearLayout decelRow = new LinearLayout(context);
        decelRow.setGravity(Gravity.CENTER_VERTICAL);
        decelRow.addView(AppUi.text(context, "减速度灵敏度", 15, AppUi.TEXT),
                new LinearLayout.LayoutParams(0, -2, 1));
        essDecelValue = AppUi.text(context, "", 22, AppUi.ACCENT);
        essDecelValue.setTypeface(null, Typeface.BOLD);
        decelRow.addView(essDecelValue);
        essControlsBox.addView(decelRow);
        essControlsBox.addView(AppUi.space(context, 8));

        LinearLayout decelCtrl = new LinearLayout(context);
        decelCtrl.setGravity(Gravity.CENTER_VERTICAL);
        essDecelMinus = stepButton(context, "−", "降低 0.1 m/s²", () -> setEssDecel(essDecelTenthsMs2 - 1));
        essDecelPlus = stepButton(context, "+", "提高 0.1 m/s²", () -> setEssDecel(essDecelTenthsMs2 + 1));
        decelCtrl.addView(essDecelMinus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        essDecelSlider = new UiSlider(context);
        essDecelSlider.setRange(F90mV5Patcher.UI_MIN_ESS_DECEL_TENTHS_MS2, F90mV5Patcher.UI_MAX_ESS_DECEL_TENTHS_MS2);
        essDecelSlider.setOnValueChangedListener(v -> setEssDecel(Math.round(v)));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(0, dp(46), 1);
        dLp.setMargins(dp(8), 0, dp(8), 0);
        decelCtrl.addView(essDecelSlider, dLp);
        decelCtrl.addView(essDecelPlus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        essControlsBox.addView(decelCtrl);

        essDecelDetail = AppUi.text(context, "", 13, AppUi.TEXT);
        essDecelDetail.setPadding(0, dp(8), 0, 0);
        essControlsBox.addView(essDecelDetail);

        essControlsBox.addView(AppUi.space(context, 14));
        LinearLayout spdRow = new LinearLayout(context);
        spdRow.setGravity(Gravity.CENTER_VERTICAL);
        spdRow.addView(AppUi.text(context, "最低生效车速", 15, AppUi.TEXT),
                new LinearLayout.LayoutParams(0, -2, 1));
        essSpeedValue = AppUi.text(context, "", 22, AppUi.ACCENT);
        essSpeedValue.setTypeface(null, Typeface.BOLD);
        spdRow.addView(essSpeedValue);
        essControlsBox.addView(spdRow);
        essControlsBox.addView(AppUi.space(context, 8));

        LinearLayout spdCtrl = new LinearLayout(context);
        spdCtrl.setGravity(Gravity.CENTER_VERTICAL);
        essSpeedMinus = stepButton(context, "−", "降低 1 km/h", () -> setEssMinSpeed(essMinSpeedKmh - 1));
        essSpeedPlus = stepButton(context, "+", "提高 1 km/h", () -> setEssMinSpeed(essMinSpeedKmh + 1));
        spdCtrl.addView(essSpeedMinus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        essSpeedSlider = new UiSlider(context);
        essSpeedSlider.setRange(F90mV5Patcher.UI_MIN_ESS_SPEED_KMH, F90mV5Patcher.UI_MAX_ESS_SPEED_KMH);
        essSpeedSlider.setOnValueChangedListener(v -> setEssMinSpeed(Math.round(v)));
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(0, dp(46), 1);
        vLp.setMargins(dp(8), 0, dp(8), 0);
        spdCtrl.addView(essSpeedSlider, vLp);
        spdCtrl.addView(essSpeedPlus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        essControlsBox.addView(spdCtrl);

        essSpeedDetail = AppUi.text(context, "", 13, AppUi.TEXT);
        essSpeedDetail.setPadding(0, dp(8), 0, 0);
        essControlsBox.addView(essSpeedDetail);

        essCard.addView(essControlsBox);
        v54ControlsContainer.addView(essCard);

        // Card 4: Combo lock & flashing note
        v54ControlsContainer.addView(AppUi.space(context, 12));
        LinearLayout infoCard = AppUi.card(context);
        infoCard.addView(AppUi.text(context, "表显 25 回锁 & 刷写说明", 15, AppUi.TEXT));
        infoCard.addView(note(context,
                "• 停稳 < 0.5 km/h（ESC 在线）：按住左转 + 加挡 '+' 保持 2 秒切换表显 25 km/h，断电记忆在 0x0801E000。\n"
                        + "• 提示音反馈：1 声 = 已回锁 25，2 声 = 已解锁全速，3 声 = Flash 写失败警告。\n"
                        + "• 传输通道自动锁定 F90M 128 B 标准分包（811 包），仅修改目标参数常量字，不重编汇编逻辑。"));
        v54ControlsContainer.addView(infoCard);

        body.addView(v54ControlsContainer);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        nextButton = AppUi.button(context, "", true);
        root.addView(nextButton, new LinearLayout.LayoutParams(-1, -2));

        v54ModeSwitch.setOnCheckedChangeListener((b, c) -> refresh());
        nitroSwitch.setOnCheckedChangeListener((b, c) -> refresh());
        essSwitch.setOnCheckedChangeListener((b, c) -> refresh());
        nextButton.setOnClickListener(v -> {
            nextButton.setEnabled(false);
            F90mV5Patcher.Options opts = currentOptions();
            dismiss();
            listener.onConfirm(opts);
        });

        setContentView(root);
        setCanceledOnTouchOutside(false);
        refresh();
    }

    private Switch makeSwitch(Context context, String label, boolean checked) {
        Switch sw = new Switch(context);
        sw.setText(label);
        sw.setTextColor(AppUi.TEXT);
        sw.setTextSize(16);
        sw.setTypeface(null, Typeface.BOLD);
        sw.setSwitchPadding(dp(12));
        sw.setMinHeight(dp(46));
        sw.setChecked(checked);
        return sw;
    }

    private TextView note(Context context, String message) {
        TextView text = AppUi.text(context, message, 13, AppUi.MUTED);
        text.setLineSpacing(dp(4), 1);
        text.setPadding(0, dp(8), 0, 0);
        return text;
    }

    private TextView stepButton(Context context, String label, String desc, Runnable action) {
        TextView button = AppUi.button(context, label, false);
        button.setPadding(0, 0, 0, 0);
        button.setTextSize(20);
        button.setContentDescription(desc);
        button.setOnClickListener(v -> action.run());
        return button;
    }

    private void setNitroAmps(int amps) {
        nitroEnterAmps = Math.max(F90mV5Patcher.UI_MIN_NITRO_AMPS,
                Math.min(F90mV5Patcher.UI_MAX_NITRO_AMPS, amps));
        refresh();
    }

    private void setEssDecel(int tenths) {
        essDecelTenthsMs2 = Math.max(F90mV5Patcher.UI_MIN_ESS_DECEL_TENTHS_MS2,
                Math.min(F90mV5Patcher.UI_MAX_ESS_DECEL_TENTHS_MS2, tenths));
        refresh();
    }

    private void setEssMinSpeed(int kmh) {
        essMinSpeedKmh = Math.max(F90mV5Patcher.UI_MIN_ESS_SPEED_KMH,
                Math.min(F90mV5Patcher.UI_MAX_ESS_SPEED_KMH, kmh));
        refresh();
    }

    private F90mV5Patcher.Options currentOptions() {
        return new F90mV5Patcher.Options(
                v54ModeSwitch.isChecked() ? F90mV5Patcher.Mode.V5_4_SUITE : F90mV5Patcher.Mode.SPEED_ONLY,
                nitroSwitch.isChecked(),
                nitroEnterAmps,
                essSwitch.isChecked(),
                essDecelTenthsMs2,
                essMinSpeedKmh
        );
    }

    private void refresh() {
        boolean v54 = v54ModeSwitch.isChecked();
        v54ControlsContainer.setVisibility(v54 ? View.VISIBLE : View.GONE);
        if (!v54) {
            nextButton.setText("下一步 · 仅刷写原版解速固件");
            return;
        }

        boolean nitroOn = nitroSwitch.isChecked();
        nitroThresholdBox.setVisibility(nitroOn ? View.VISIBLE : View.GONE);
        F90mV5Patcher.Options opts = currentOptions();
        if (nitroOn) {
            nitroSlider.setValue(nitroEnterAmps);
            nitroMinus.setEnabled(nitroEnterAmps > F90mV5Patcher.UI_MIN_NITRO_AMPS);
            nitroPlus.setEnabled(nitroEnterAmps < F90mV5Patcher.UI_MAX_NITRO_AMPS);
            nitroEnterValue.setText(nitroEnterAmps + " A");
            nitroExitValue.setText("高于 " + nitroEnterAmps + " A 点亮紫闪，回落至 " + opts.nitroExitLabel() + " 以下退出");
        }

        boolean essOn = essSwitch.isChecked();
        essControlsBox.setVisibility(essOn ? View.VISIBLE : View.GONE);
        if (essOn) {
            essDecelSlider.setValue(essDecelTenthsMs2);
            essDecelMinus.setEnabled(essDecelTenthsMs2 > F90mV5Patcher.UI_MIN_ESS_DECEL_TENTHS_MS2);
            essDecelPlus.setEnabled(essDecelTenthsMs2 < F90mV5Patcher.UI_MAX_ESS_DECEL_TENTHS_MS2);
            essDecelValue.setText(opts.essDecelMs2Label());
            double kmhs = essDecelTenthsMs2 * 0.36;
            double drop04 = kmhs * 0.4;
            essDecelDetail.setText(String.format(Locale.US,
                    "等效 %.2f km/h/s · 0.4 秒滑窗连续降速 ≥ %.1f km/h 触发", kmhs, drop04));

            essSpeedSlider.setValue(essMinSpeedKmh);
            essSpeedMinus.setEnabled(essMinSpeedKmh > F90mV5Patcher.UI_MIN_ESS_SPEED_KMH);
            essSpeedPlus.setEnabled(essMinSpeedKmh < F90mV5Patcher.UI_MAX_ESS_SPEED_KMH);
            essSpeedValue.setText(essMinSpeedKmh + " km/h");
            essSpeedDetail.setText("当前速度 ≥ " + essMinSpeedKmh + " km/h 且持续捏刹 ≥ 20 ms 时允许激活 ESS");
        }

        nextButton.setText("下一步 · 生成 V5.4 并确认刷写");
    }

    @Override
    public void show() {
        Window window = getWindow();
        if (window != null) window.setWindowAnimations(R.style.AppPageDialogAnimation);
        super.show();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setStatusBarColor(AppUi.BG);
            window.setNavigationBarColor(AppUi.BG);
        }
    }

    private int dp(float value) {
        return AppUi.dp(getContext(), value);
    }
}
