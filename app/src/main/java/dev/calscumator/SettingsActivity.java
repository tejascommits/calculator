package dev.calscumator;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends CalculatorPage {
    static final String KEYPAD_HAPTICS = "keypad_haptics";
    private static final String KEYPAD_INTENSITY = "keypad_intensity";
    static final String BUTTON_ANIMATIONS = "button_animations";
    static final String BUTTON_SOUNDS = "button_sounds";

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("MainActivity", MODE_PRIVATE);
    }

    static boolean isEnabled(Context context, String setting) {
        return preferences(context).getBoolean(setting, true);
    }

    static boolean animationsEnabled(Context context) {
        return ValueAnimator.areAnimatorsEnabled() && isEnabled(context, BUTTON_ANIMATIONS);
    }

    static KeypadHaptics.Intensity keypadIntensity(Context context) {
        KeypadHaptics.Intensity[] levels = KeypadHaptics.Intensity.values();
        int saved = preferences(context).getInt(KEYPAD_INTENSITY, KeypadHaptics.Intensity.MEDIUM.ordinal());
        return saved >= 0 && saved < levels.length ? levels[saved] : KeypadHaptics.Intensity.MEDIUM;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(options);
        content.addView(scroll, -1, -1);

        addAppearanceOptions(options);
        addSwitch(options, "Button animations", BUTTON_ANIMATIONS);
        addDivider(options);
        addVibrationControls(options);
        addDivider(options);
        addSwitch(options, "Button sounds", BUTTON_SOUNDS);
        addDivider(options);
        addWebsiteShortcut(options);

        TextView appInfo = new TextView(this);
        appInfo.setText("Version " + BuildConfig.VERSION_NAME + "\nCreated by Tejas Londhe");
        appInfo.setTextColor(getColor(R.color.calculator_secondary_text));
        appInfo.setTextSize(13);
        appInfo.setLineSpacing(dp(4), 1f);
        appInfo.setPadding(dp(12), dp(22), dp(12), dp(8));
        options.addView(appInfo, -1, -2);
    }

    private void addWebsiteShortcut(LinearLayout options) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setFocusable(true);
        ColorStateList ripple = ColorStateList.valueOf(getColor(R.color.calculator_touch_ripple));
        row.setBackground(new RippleDrawable(ripple, null, new ColorDrawable(Color.WHITE)));

        TextView label = new TextView(this);
        label.setText("1+ shortcut website");
        label.setTextSize(16);
        label.setTextColor(getColor(R.color.calculator_text));
        row.addView(label, -1, -2);
        TextView summary = new TextView(this);
        summary.setTextSize(13);
        summary.setTextColor(getColor(R.color.calculator_secondary_text));
        summary.setPadding(0, dp(3), 0, 0);
        summary.setSingleLine();
        summary.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(summary, -1, -2);
        updateWebsiteSummary(summary, ShortcutWebsite.load(this));
        row.setOnClickListener(view -> editShortcutWebsite(summary));
        options.addView(row, -1, -2);
    }

    private void updateWebsiteSummary(TextView summary, String address) {
        summary.setText(address.isEmpty() ? "No website set" : address);
    }

    private void editShortcutWebsite(TextView summary) {
        EditText url = new EditText(this);
        url.setSingleLine();
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("https://example.com");
        url.setContentDescription("Website URL");
        url.setText(ShortcutWebsite.load(this));
        url.setSelectAllOnFocus(true);

        LinearLayout field = new LinearLayout(this);
        field.setPadding(dp(24), dp(8), dp(24), 0);
        field.addView(url, -1, -2);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("1+ shortcut website")
                .setMessage("Leave blank to clear the shortcut.")
                .setView(field)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                try {
                    String address = ShortcutWebsite.normalize(url.getText().toString());
                    ShortcutWebsite.save(this, address);
                    updateWebsiteSummary(summary, address);
                    dialog.dismiss();
                } catch (IllegalArgumentException invalidUrl) {
                    url.setError(invalidUrl.getMessage());
                }
            });
            url.requestFocus();
        });
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        dialog.show();
    }

    private void addAppearanceOptions(LinearLayout options) {
        TextView heading = new TextView(this);
        heading.setText("Appearance");
        heading.setTextSize(14);
        heading.setTextColor(getColor(R.color.calculator_secondary_text));
        heading.setPadding(dp(12), 0, 0, dp(8));
        heading.setAccessibilityHeading(true);
        options.addView(heading, -1, -2);

        RadioGroup choices = new RadioGroup(this);
        choices.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable track = capsule(getColor(R.color.calculator_surface), 28);
        track.setStroke(dp(1), getColor(R.color.calculator_utility_key));
        choices.setBackground(track);
        choices.setPadding(dp(4), dp(4), dp(4), dp(4));

        Appearance selected = Appearance.load(this);
        for (Appearance appearance : Appearance.values()) {
            RadioButton choice = new RadioButton(this);
            choice.setId(View.generateViewId());
            choice.setTag(appearance);
            choice.setText(appearance.label);
            choice.setButtonDrawable(0);
            choice.setGravity(Gravity.CENTER);
            choice.setSingleLine();
            choice.setHorizontallyScrolling(false);
            choice.setPadding(dp(4), 0, dp(4), 0);
            choice.setAutoSizeTextTypeUniformWithConfiguration(10, 16, 1, TypedValue.COMPLEX_UNIT_SP);
            int[] checked = {android.R.attr.state_checked};
            choice.setTextColor(new ColorStateList(new int[][]{checked, {}},
                    new int[]{getColor(R.color.calculator_accent), getColor(R.color.calculator_text)}));
            StateListDrawable indicator = new StateListDrawable();
            indicator.addState(checked, capsule(getColor(R.color.calculator_operator_key), 24));
            indicator.addState(new int[0], capsule(Color.TRANSPARENT, 24));
            ColorStateList ripple = ColorStateList.valueOf(getColor(R.color.calculator_touch_ripple));
            choice.setBackground(new RippleDrawable(ripple, indicator, capsule(Color.WHITE, 24)));
            choices.addView(choice, new RadioGroup.LayoutParams(0, dp(48), 1f));
            if (appearance == selected) choices.check(choice.getId());
        }
        choices.setOnCheckedChangeListener((group, id) -> {
            View chosen = group.findViewById(id);
            if (chosen == null) return;
            Appearance appearance = (Appearance) chosen.getTag();
            if (appearance == Appearance.load(this)) return;
            appearance.save(this);
            recreate();
        });
        LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(-1, -2);
        row.bottomMargin = dp(16);
        options.addView(choices, row);
    }

    private void addSwitch(LinearLayout options, String label, String setting) {
        Switch toggle = addToggle(options, label, isEnabled(this, setting));
        toggle.setOnCheckedChangeListener((button, checked) ->
                preferences(this).edit().putBoolean(setting, checked).apply());
    }

    private void addVibrationControls(LinearLayout options) {
        Switch toggle = addToggle(options, "Keypad vibration", isEnabled(this, KEYPAD_HAPTICS));
        LinearLayout intensity = new LinearLayout(this);
        intensity.setOrientation(LinearLayout.VERTICAL);
        intensity.setPadding(dp(12), dp(4), dp(12), dp(4));
        intensity.setVisibility(toggle.isChecked() ? View.VISIBLE : View.GONE);
        options.addView(intensity, -1, -2);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        intensity.addView(heading, -1, -2);
        TextView label = new TextView(this);
        label.setText("Vibration intensity");
        label.setTextColor(getColor(R.color.calculator_secondary_text));
        heading.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView value = new TextView(this);
        value.setTextColor(getColor(R.color.calculator_accent));
        heading.addView(value, -2, -2);

        KeypadHaptics.Intensity[] levels = KeypadHaptics.Intensity.values();
        SeekBar slider = new SeekBar(this);
        slider.setMax(levels.length - 1);
        slider.setProgress(keypadIntensity(this).ordinal());
        intensity.addView(slider, -1, dp(48));

        updateIntensityLabel(slider, value, keypadIntensity(this));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                KeypadHaptics.Intensity selected = levels[progress];
                updateIntensityLabel(bar, value, selected);
                if (fromUser) {
                    preferences(SettingsActivity.this).edit().putInt(KEYPAD_INTENSITY, progress).apply();
                    KeypadHaptics.pulse(SettingsActivity.this, selected);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        toggle.setOnCheckedChangeListener((button, checked) -> {
            preferences(this).edit().putBoolean(KEYPAD_HAPTICS, checked).apply();
            intensity.setVisibility(checked ? View.VISIBLE : View.GONE);
            if (checked) KeypadHaptics.pulse(this, keypadIntensity(this));
        });
    }

    private void updateIntensityLabel(SeekBar slider, TextView value, KeypadHaptics.Intensity intensity) {
        value.setText(intensity.label);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            slider.setContentDescription("Vibration intensity");
            slider.setStateDescription(intensity.label);
        } else {
            slider.setContentDescription("Vibration intensity, " + intensity.label);
        }
    }

    private Switch addToggle(LinearLayout options, String label, boolean checked) {
        Switch toggle = new Switch(this);
        toggle.setText(label);
        toggle.setTextColor(getColor(R.color.calculator_text));
        toggle.setTextSize(16);
        toggle.setMinHeight(dp(56));
        toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setPadding(dp(12), dp(8), dp(12), dp(8));
        toggle.setSwitchPadding(dp(12));
        toggle.setChecked(checked);

        ColorStateList ripple = ColorStateList.valueOf(getColor(R.color.calculator_touch_ripple));
        toggle.setBackground(new RippleDrawable(ripple, null, new ColorDrawable(Color.WHITE)));
        options.addView(toggle, -1, -2);
        return toggle;
    }

    private void addDivider(LinearLayout options) {
        View divider = new View(this);
        divider.setBackgroundColor(getColor(R.color.calculator_surface));
        LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(-1, dp(1));
        line.setMarginStart(dp(12));
        line.setMarginEnd(dp(12));
        options.addView(divider, line);
    }

    private GradientDrawable capsule(int color, int cornerRadius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(cornerRadius));
        return shape;
    }
}
