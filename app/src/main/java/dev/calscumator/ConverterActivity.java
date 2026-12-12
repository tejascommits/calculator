package dev.calscumator;

import static dev.calscumator.Conversions.Category.*;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.view.animation.DecelerateInterpolator;

public class ConverterActivity extends CalculatorPage {
    private static final Conversions.Category[][] GROUPS = {
            {CURRENCY},
            {LENGTH, AREA, VOLUME, WEIGHT},
            {TEMPERATURE, SPEED, PRESSURE, POWER},
            {NUMBER_SYSTEM}
    };
    private boolean openingCategory;
    private InternetConnection internet;
    private LinearLayout currencyRow;
    private TextView currencyExamples;

    @Override int pageBackground() {
        return getColor(R.color.converter_background);
    }

    static int accentResource(Conversions.Category category) {
        switch (category) {
            case CURRENCY:
            case NUMBER_SYSTEM:
                return R.color.converter_blue;
            case LENGTH:
            case AREA:
            case VOLUME:
            case WEIGHT:
                return R.color.converter_teal;
            default:
                return R.color.converter_orange;
        }
    }

    private static int iconResource(Conversions.Category category) {
        switch (category) {
            case CURRENCY: return R.drawable.ic_unit_currency;
            case LENGTH: return R.drawable.ic_unit_length;
            case AREA: return R.drawable.ic_unit_area;
            case VOLUME: return R.drawable.ic_unit_volume;
            case WEIGHT: return R.drawable.ic_unit_weight;
            case TEMPERATURE: return R.drawable.ic_unit_temperature;
            case SPEED: return R.drawable.ic_unit_speed;
            case PRESSURE: return R.drawable.ic_unit_pressure;
            case POWER: return R.drawable.ic_unit_power;
            case NUMBER_SYSTEM: return R.drawable.ic_unit_bases;
            default: throw new IllegalArgumentException("Missing icon for " + category);
        }
    }

    @Override protected void onStart() {
        super.onStart();
        internet.start();
    }

    @Override protected void onStop() {
        internet.stop();
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        openingCategory = false;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        internet = new InternetConnection(this, connected -> {
            currencyRow.setEnabled(connected);
            currencyRow.setAlpha(connected ? 1f : 0.58f);
            currencyExamples.setText(connected ? "Live rates for " + CURRENCY.units.length + " currencies"
                    : "Internet required");
        });
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        content.addView(scroll, -1, -1);

        for (int index = 0; index < GROUPS.length; index++) {
            LinearLayout section = new LinearLayout(this);
            section.setOrientation(LinearLayout.VERTICAL);
            section.setBackground(rounded(getColor(R.color.converter_panel), dp(18)));
            section.setClipToOutline(true);
            LinearLayout.LayoutParams panel = new LinearLayout.LayoutParams(-1, -2);
            panel.bottomMargin = dp(14);
            list.addView(section, panel);
            for (int item = 0; item < GROUPS[index].length; item++) {
                if (item != 0) addDivider(section);
                addCategory(section, GROUPS[index][item]);
            }
            if (state == null && SettingsActivity.animationsEnabled(this)) {
                section.setAlpha(0f);
                section.setTranslationY(dp(16));
                section.animate().alpha(1f).translationY(0f).setDuration(245).setStartDelay(index * 44L)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
        }
    }

    private void addDivider(LinearLayout section) {
        View divider = new View(this);
        divider.setBackgroundColor(getColor(R.color.converter_divider));
        LinearLayout.LayoutParams line = new LinearLayout.LayoutParams(-1, dp(1));
        line.setMarginStart(dp(64));
        line.setMarginEnd(dp(16));
        section.addView(divider, line);
    }

    private void addCategory(LinearLayout section, Conversions.Category category) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(14), dp(10));
        row.setMinimumHeight(dp(54));
        int accent = getColor(accentResource(category));
        ColorStateList ripple = ColorStateList.valueOf((accent & 0x00ffffff) | 0x33000000);
        row.setBackground(new RippleDrawable(ripple, null, new ColorDrawable(Color.WHITE)));

        ImageView mark = new ImageView(this);
        mark.setImageResource(iconResource(category));
        mark.setImageTintList(ColorStateList.valueOf(accent));
        mark.setScaleType(ImageView.ScaleType.CENTER);
        mark.setBackground(rounded((accent & 0x00ffffff) | 0x24000000, dp(10)));
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(mark, dp(36), dp(36));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams labelLayout = new LinearLayout.LayoutParams(0, -2, 1f);
        labelLayout.setMarginStart(dp(14));
        row.addView(labels, labelLayout);

        TextView title = new TextView(this);
        title.setText(category.title);
        title.setTextSize(17);
        title.setTextColor(getColor(R.color.converter_text));
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        labels.addView(title, -1, -2);

        if (category == CURRENCY || category == NUMBER_SYSTEM) {
            TextView details = new TextView(this);
            details.setText(category.examples);
            details.setTextColor(getColor(R.color.converter_secondary_text));
            details.setTextSize(13);
            details.setPadding(0, dp(3), 0, 0);
            labels.addView(details, -1, -2);
            if (category == CURRENCY) {
                currencyRow = row;
                currencyExamples = details;
            }
        }

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_unit_chevron);
        chevron.setScaleType(ImageView.ScaleType.CENTER);
        chevron.setImageTintList(ColorStateList.valueOf(getColor(R.color.converter_secondary_text)));
        chevron.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(chevron, dp(22), dp(24));

        section.addView(row, -1, -2);
        row.setFocusable(true);
        row.setOnClickListener(view -> {
            if (openingCategory) return;
            if (category == CURRENCY && !internet.isAvailable()) return;
            openingCategory = true;
            Runnable open = () -> startActivity(new Intent(this, ConversionActivity.class)
                    .putExtra(ConversionActivity.CATEGORY, category.name()));
            if (SettingsActivity.animationsEnabled(this)) {
                animateCategoryTap(row, mark, chevron, open);
            } else {
                open.run();
            }
        });
    }

    private void animateCategoryTap(View row, View badge, View chevron, Runnable open) {
        int direction = row.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1 : 1;
        int travel = dp(8) * direction;
        OvershootInterpolator spring = new OvershootInterpolator(2.7f);
        ValueAnimator bounce = ValueAnimator.ofFloat(0f, 1f);
        bounce.setDuration(210);
        bounce.setInterpolator(new LinearInterpolator());
        bounce.addUpdateListener(frame -> {
            float progress = (float) frame.getAnimatedValue();
            float springPosition = spring.getInterpolation(progress);
            float scale = 0.77f + 0.23f * springPosition;
            badge.setScaleX(scale);
            badge.setScaleY(scale);
            badge.setRotation(-12f * direction * (1f - springPosition));
            chevron.setTranslationX(travel * (float) Math.sin(Math.PI * progress));
        });
        bounce.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                badge.setScaleX(1f);
                badge.setScaleY(1f);
                badge.setRotation(0f);
                chevron.setTranslationX(0f);
                if (!isFinishing() && !isDestroyed() && hasWindowFocus()) open.run();
                else openingCategory = false;
            }
        });
        bounce.start();
    }

    private GradientDrawable rounded(int color, float radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        return shape;
    }
}
