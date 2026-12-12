package dev.calscumator;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DateFormat;
import java.util.Date;
import org.json.JSONException;

public class ConversionActivity extends CalculatorPage {
    static final String CATEGORY = "conversion_category";
    private static final long RATE_REFRESH_INTERVAL_MS = 30_000;
    private Conversions.Category category;
    private EditText input;
    private Spinner from;
    private Spinner to;
    private TextView output;
    private TextView status;
    private Button swap;
    private Button refresh;
    private CurrencyRates rates;
    private InternetConnection internet;
    private boolean online;
    private int rateRequest;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable nextRefresh = this::refreshRates;

    @Override int pageBackground() {
        return getColor(R.color.converter_background);
    }

    @Override protected void onCreate(Bundle state) {
        category = Conversions.Category.valueOf(getIntent().getStringExtra(CATEGORY));
        setTitle(category.title);
        super.onCreate(state);

        ScrollView scroll = new ScrollView(this);
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(form);
        content.addView(scroll, -1, -1);
        form.setFocusableInTouchMode(true);
        form.requestFocus();

        input = new EditText(this);
        input.setId(View.generateViewId());
        input.setSingleLine(true);
        input.setTextSize(28);
        input.setInputType(category == Conversions.Category.NUMBER_SYSTEM
                ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                : InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                        | InputType.TYPE_NUMBER_FLAG_SIGNED);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(128)});
        input.setHint(category == Conversions.Category.NUMBER_SYSTEM ? "Enter an integer" : "Enter a value");
        form.addView(label("Value", input), -1, -2);
        form.addView(input, -1, -2);

        from = addUnitSelector(form, "From");
        to = addUnitSelector(form, "To");
        from.setSelection(state == null ? 0 : state.getInt("from"));
        to.setSelection(state == null ? 1 : state.getInt("to"));

        swap = new Button(this);
        swap.setText("Swap");
        int accent = getColor(ConverterActivity.accentResource(category));
        swap.setTextColor(accent);
        swap.setOnClickListener(view -> {
            int source = from.getSelectedItemPosition();
            from.setSelection(to.getSelectedItemPosition());
            to.setSelection(source);
            updateResult();
        });
        form.addView(swap, -1, -2);

        LinearLayout resultCard = new LinearLayout(this);
        resultCard.setOrientation(LinearLayout.VERTICAL);
        resultCard.setPadding(dp(18), dp(6), dp(18), dp(8));
        GradientDrawable resultBackground = new GradientDrawable();
        resultBackground.setColor(getColor(R.color.converter_panel));
        resultBackground.setStroke(dp(1), getColor(R.color.converter_divider));
        resultBackground.setCornerRadius(dp(16));
        resultCard.setBackground(resultBackground);
        LinearLayout.LayoutParams resultLayout = new LinearLayout.LayoutParams(-1, -2);
        resultLayout.topMargin = dp(12);
        resultLayout.bottomMargin = dp(12);
        form.addView(resultCard, resultLayout);
        resultCard.addView(label("Result", null), -1, -2);
        output = new TextView(this);
        output.setTextSize(32);
        output.setTextColor(accent);
        output.setTypeface(output.getTypeface(), Typeface.BOLD);
        output.setTextIsSelectable(true);
        output.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        resultCard.addView(output, -1, -2);

        status = new TextView(this);
        status.setTextColor(getColor(R.color.converter_secondary_text));
        status.setPadding(0, dp(8), 0, dp(8));
        resultCard.addView(status, -1, -2);

        if (category == Conversions.Category.CURRENCY) {
            refresh = new Button(this);
            refresh.setText("Refresh rates");
            refresh.setOnClickListener(view -> refreshRates());
            form.addView(refresh, -1, -2);
            internet = new InternetConnection(this, this::setCurrencyOnline);
            setCurrencyOnline(false);
        }

        AdapterView.OnItemSelectedListener unitChanged = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateResult();
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        from.setOnItemSelectedListener(unitChanged);
        to.setOnItemSelectedListener(unitChanged);
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                updateResult();
            }
            @Override public void afterTextChanged(Editable text) {}
        });
        input.setText(state == null ? "1" : state.getString("input", ""));
        updateResult();
    }

    @Override protected void onStart() {
        super.onStart();
        if (internet != null) internet.start();
    }

    @Override protected void onStop() {
        if (internet != null) {
            internet.stop();
            setCurrencyOnline(false);
        }
        super.onStop();
    }

    private void setCurrencyOnline(boolean connected) {
        online = connected;
        input.setEnabled(connected);
        from.setEnabled(connected);
        to.setEnabled(connected);
        swap.setEnabled(connected);
        if (connected) {
            refreshRates();
        } else {
            rateRequest++;
            main.removeCallbacks(nextRefresh);
            rates = null;
            refresh.setEnabled(false);
            refresh.setText("Refresh rates");
            showResult("—", "Connect to the internet to convert currencies.");
        }
    }

    private Spinner addUnitSelector(LinearLayout form, String title) {
        Spinner selector = new Spinner(this);
        selector.setId(View.generateViewId());
        selector.setMinimumHeight(dp(48));
        selector.setPrompt(title);
        ArrayAdapter<Conversions.Unit> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, category.units);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selector.setAdapter(adapter);
        form.addView(label(title, selector), -1, -2);
        form.addView(selector, -1, -2);
        return selector;
    }

    private TextView label(String title, View field) {
        TextView label = new TextView(this);
        label.setText(title);
        label.setTextColor(getColor(R.color.converter_secondary_text));
        label.setTextSize(14);
        label.setPadding(0, dp(12), 0, dp(4));
        if (field != null) label.setLabelFor(field.getId());
        return label;
    }

    private void updateResult() {
        Conversions.Unit source = (Conversions.Unit) from.getSelectedItem();
        Conversions.Unit target = (Conversions.Unit) to.getSelectedItem();
        if (source == null || target == null) return;
        String value = input.getText().toString().trim();
        String message = "";
        BigDecimal exchangeRate = null;
        if (category == Conversions.Category.CURRENCY) {
            if (!online || !internet.isAvailable()) {
                showResult("—", "Connect to the internet to convert currencies.");
                return;
            }
            exchangeRate = rates == null ? null : rates.rate(source.name, target.name);
            if (exchangeRate == null) {
                showResult("—", refresh.isEnabled()
                        ? "Rate unavailable. Try refreshing."
                        : "Loading exchange rates…");
                return;
            }
            String checkedTime = DateFormat.getTimeInstance(DateFormat.MEDIUM)
                    .format(new Date(rates.checkedAtMillis));
            message = "Coinbase reference rate · Checked " + checkedTime;
        }
        if (value.isEmpty()) {
            showResult("—", message);
            return;
        }
        try {
            String result = exchangeRate == null ? Conversions.convert(value, source, target)
                    : Conversions.format(Conversions.decimal(value).multiply(exchangeRate));
            showResult(result, message);
        } catch (NumberFormatException invalidInput) {
            showResult("—", category == Conversions.Category.NUMBER_SYSTEM
                    ? "Enter a valid integer for the From base." : "Enter a valid number.");
        }
    }

    private void showResult(String result, String message) {
        status.setText(message);
        status.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
        if (result.contentEquals(output.getText())) return;
        output.setText(result);
        output.animate().cancel();
        if (!"—".equals(result) && SettingsActivity.animationsEnabled(this)) {
            output.setPivotX(getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL
                    ? output.getWidth() : 0f);
            output.setAlpha(0.45f);
            output.setTranslationY(dp(9));
            output.setScaleX(0.96f);
            output.setScaleY(0.96f);
            output.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(240)
                    .setInterpolator(new DecelerateInterpolator()).start();
        } else {
            output.setAlpha(1f);
            output.setTranslationY(0f);
            output.setScaleX(1f);
            output.setScaleY(1f);
        }
    }

    private void refreshRates() {
        if (!online || !internet.isAvailable()) return;
        main.removeCallbacks(nextRefresh);
        int request = ++rateRequest;
        refresh.setEnabled(false);
        refresh.setText("Refreshing rates…");
        updateResult();
        new Thread(() -> {
            CurrencyRates fetched;
            try {
                fetched = CurrencyRates.fetch();
            } catch (IOException | JSONException | NumberFormatException unavailable) {
                fetched = null;
            }
            CurrencyRates latest = fetched;
            main.post(() -> {
                if (request != rateRequest || !online || isDestroyed() || isFinishing()) return;
                rates = latest;
                refresh.setEnabled(true);
                refresh.setText("Refresh rates");
                updateResult();
                main.postDelayed(nextRefresh, RATE_REFRESH_INTERVAL_MS);
            });
        }, "currency-rate-refresh").start();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("from", from.getSelectedItemPosition());
        state.putInt("to", to.getSelectedItemPosition());
        state.putString("input", input.getText().toString());
    }

}
