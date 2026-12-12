package dev.calscumator;

import android.app.*;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import android.graphics.drawable.*;
import android.content.res.ColorStateList;
import android.content.Intent;
import java.util.ArrayList;
import static android.widget.LinearLayout.LayoutParams;

public class MainActivity extends ThemedActivity {
    static final int KEYPAD_COLUMNS = 4;
    static final String[] KEYPAD_ROWS = {"AC % ⌫ ÷", "7 8 9 ×", "4 5 6 −", "1 2 3 +", "00 0 . ="};
    Calculator calc = new Calculator();
    ArrayList<String> history = new ArrayList<>();
    CalculatorDisplay display;
    private TextView completedCalculation;
    private final ArrayList<View> animatedButtons = new ArrayList<>();
    private final int[] buttonLocation = new int[2];
    private View pressedButton;
    private View tapButton;
    private View backspaceButton;
    private boolean repeatingBackspace;
    private boolean keypadVibrationEnabled;
    private KeypadHaptics.Intensity keypadIntensity;
    private final Runnable holdButton = this::repeatBackspace;
    private boolean trackingButtonGesture;
    private boolean headerAnimationRunning;
    private static final int HISTORY_REQUEST = 1;
    private static final long BACKSPACE_REPEAT_MS = 110;
    private static final Uri CREATOR_PROFILE = Uri.parse("https://github.com/tejascommits");

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    LinearLayout group(boolean vertical) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        return layout;
    }

    TextView label(String title, int size, int color) {
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setSingleLine();
        t.setHorizontallyScrolling(false);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        return t;
    }

    void surface(View view, int color, int shapeType) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setShape(shapeType);
        ColorStateList ripple = ColorStateList.valueOf(getColor(R.color.calculator_touch_ripple));
        view.setBackground(new RippleDrawable(ripple, shape, null));
        if (shapeType == GradientDrawable.RECTANGLE) {
            view.addOnLayoutChangeListener((button, left, top, right, bottom,
                    oldLeft, oldTop, oldRight, oldBottom) ->
                    shape.setCornerRadius(Math.min(right - left, bottom - top) * EqualsGlow.CORNER_FRACTION));
        }
        animatedButtons.add(view);
    }

    private View buttonAt(float x, float y) {
        for (View button : animatedButtons) {
            // Use the layout bounds so the hit area doesn't shrink during the animation.
            ((View) button.getParent()).getLocationOnScreen(buttonLocation);
            int left = buttonLocation[0] + button.getLeft();
            int top = buttonLocation[1] + button.getTop();
            if (x >= left && x < left + button.getWidth()
                    && y >= top && y < top + button.getHeight()) {
                return button;
            }
        }
        return null;
    }

    private void animatePressedButton(View button) {
        if (pressedButton == button) return;
        boolean animate = buttonAnimationsEnabled();
        if (pressedButton != null) {
            pressedButton.setPressed(false);
            if (animate) {
                pressedButton.animate().cancel();
                float startScale = Math.min(pressedButton.getScaleX(), 0.93f);
                pressedButton.setScaleX(startScale);
                pressedButton.setScaleY(startScale);
                pressedButton.animate().scaleX(1f).scaleY(1f).setDuration(220)
                        .setInterpolator(new OvershootInterpolator(2.2f)).start();
            }
        }
        pressedButton = button;
        if (button != null) {
            button.setPressed(true);
            if (animate) {
                button.animate().cancel();
                button.animate().scaleX(0.90f).scaleY(0.90f).setDuration(80)
                        .setInterpolator(new DecelerateInterpolator()).start();
            }
        }
    }

    private boolean buttonAnimationsEnabled() {
        return SettingsActivity.animationsEnabled(this);
    }

    @Override protected void onResume() {
        super.onResume();
        history = HistoryStore.load(this);
        boolean sounds = SettingsActivity.isEnabled(this, SettingsActivity.BUTTON_SOUNDS);
        keypadVibrationEnabled = SettingsActivity.isEnabled(this, SettingsActivity.KEYPAD_HAPTICS);
        keypadIntensity = SettingsActivity.keypadIntensity(this);
        for (View button : animatedButtons) {
            button.setSoundEffectsEnabled(sounds);
        }
    }

    @Override protected void onPause() {
        cancelBackspaceHold();
        super.onPause();
    }

    private void repeatBackspace() {
        if (repeatingBackspace) {
            deleteDigit();
        } else {
            if (tapButton != backspaceButton || !backspaceButton.performLongClick()) return;
            tapButton = null;
            repeatingBackspace = true;
        }
        if (calc.hasValue) backspaceButton.postDelayed(holdButton, BACKSPACE_REPEAT_MS);
    }

    private void cancelBackspaceHold() {
        if (backspaceButton != null) backspaceButton.removeCallbacks(holdButton);
        repeatingBackspace = false;
    }

    private void deleteDigit() {
        vibrateKeypad();
        calc.press("⌫");
        refresh();
    }

    private void vibrateKeypad() {
        if (keypadVibrationEnabled) KeypadHaptics.pulse(this, keypadIntensity);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelBackspaceHold();
            tapButton = buttonAt(event.getRawX(), event.getRawY());
            trackingButtonGesture = tapButton != null;
            if (trackingButtonGesture) {
                animatePressedButton(tapButton);
                if (tapButton == backspaceButton) {
                    backspaceButton.postDelayed(holdButton, ViewConfiguration.getLongPressTimeout());
                }
            }
        }
        if (!trackingButtonGesture) return super.dispatchTouchEvent(event);

        switch (action) {
            case MotionEvent.ACTION_MOVE:
                View hovered = buttonAt(event.getRawX(), event.getRawY());
                View heldTarget = repeatingBackspace ? backspaceButton : tapButton;
                if (hovered != heldTarget) {
                    cancelBackspaceHold();
                    tapButton = null;
                }
                animatePressedButton(hovered);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                cancelBackspaceHold();
                tapButton = null;
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelBackspaceHold();
                View clickedButton = tapButton;
                tapButton = null;
                trackingButtonGesture = false;
                animatePressedButton(null);
                if (action == MotionEvent.ACTION_UP && clickedButton != null
                        && clickedButton == buttonAt(event.getRawX(), event.getRawY())) {
                    clickedButton.performClick();
                }
                break;
        }
        return true;
    }

    private ImageButton headerButton(String name, int icon, int duration, Runnable openPage) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setImageTintList(ColorStateList.valueOf(getColor(R.color.calculator_text)));
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setContentDescription(name);
        button.setTooltipText(name);
        surface(button, getColor(R.color.calculator_surface), GradientDrawable.OVAL);

        button.setOnClickListener(v -> {
            ValueAnimator spin = ValueAnimator.ofInt(0, 10000);
            spin.setDuration(duration);
            spin.addUpdateListener(frame -> button.setImageLevel((int) frame.getAnimatedValue()));
            spin.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    button.setImageLevel(0);
                }
            });
            animateHeaderAction(spin, openPage);
        });
        return button;
    }

    private void animateHeaderAction(ValueAnimator animation, Runnable openPage) {
        if (headerAnimationRunning) return;
        if (!buttonAnimationsEnabled()) {
            openPage.run();
            return;
        }
        headerAnimationRunning = true;
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                headerAnimationRunning = false;
                if (!isFinishing() && !isDestroyed() && hasWindowFocus()) openPage.run();
            }
        });
        animation.start();
    }

    private void openWebLink(Uri address) {
        Intent link = new Intent(Intent.ACTION_VIEW, address);
        link.addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            startActivity(link);
        } catch (ActivityNotFoundException noBrowser) {
            Toast.makeText(this, "No browser is available to open this link.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openShortcutWebsite() {
        String address = ShortcutWebsite.load(this);
        if (address.isEmpty()) {
            Toast.makeText(this, "Set the 1+ website in Settings.", Toast.LENGTH_SHORT).show();
        } else {
            openWebLink(Uri.parse(address));
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && buttonAnimationsEnabled()) {
            getSplashScreen().setOnExitAnimationListener(opening ->
                    opening.animate().alpha(0f).setDuration(140)
                            .withEndAction(opening::remove).start());
        }
        if (state != null) {
            calc = (Calculator) state.getSerializable("calc");
        }
        boolean wide = getResources().getConfiguration().orientation == 2;
        LinearLayout root = group(!wide);
        int black = getColor(R.color.calculator_black);
        int orange = getColor(R.color.calculator_orange);
        int textColor = getColor(R.color.calculator_text);
        int accent = getColor(R.color.calculator_accent);
        root.setBackgroundColor(getColor(R.color.calculator_background));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int p = dp(14);
            v.setPadding(p + insets.getSystemWindowInsetLeft(), dp(8) + insets.getSystemWindowInsetTop(),
                    p + insets.getSystemWindowInsetRight(), p + insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout panel = group(true), header = group(false);
        LinearLayout keys = new LinearLayout(this) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int cellSize = Math.min(MeasureSpec.getSize(widthSpec) / KEYPAD_COLUMNS,
                        MeasureSpec.getSize(heightSpec) / KEYPAD_ROWS.length);
                for (int i = 0; i < getChildCount(); i++) {
                    ViewGroup.LayoutParams row = getChildAt(i).getLayoutParams();
                    row.width = cellSize * KEYPAD_COLUMNS;
                    row.height = cellSize;
                }
                super.onMeasure(widthSpec, heightSpec);
            }
        };
        keys.setOrientation(LinearLayout.VERTICAL);
        keys.setGravity((wide ? Gravity.CENTER_VERTICAL : Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL);
        root.addView(panel, wide ? new LayoutParams(0,-1,4) : new LayoutParams(-1,0,36));
        root.addView(keys, wide ? new LayoutParams(0,-1,6) : new LayoutParams(-1,0,64));
        panel.setPadding(dp(8),0,dp(8),dp(14));
        panel.addView(header, new LayoutParams(-1,dp(48)));
        CalculatorTitle title = new CalculatorTitle(this);
        title.setContentDescription("Calculator. Open Tejas Londhe’s GitHub profile");
        title.setFocusable(true);
        title.setPivotX(0f);
        animatedButtons.add(title);
        title.setOnClickListener(view ->
                animateHeaderAction(title.linkAnimation(), () -> openWebLink(CREATOR_PROFILE)));
        header.addView(title, new LayoutParams(0,-1,1));
        header.addView(headerButton("History", R.drawable.animated_history_clock, 160,
                this::showHistory), new LayoutParams(dp(48), dp(48)));
        LayoutParams converterLayout = new LayoutParams(dp(48), dp(48));
        converterLayout.setMarginStart(dp(8));
        header.addView(headerButton("Unit converter", R.drawable.ic_converter_grid, 110,
                () -> startActivity(new Intent(this, ConverterActivity.class))), converterLayout);
        LayoutParams settingsLayout = new LayoutParams(dp(48), dp(48));
        settingsLayout.setMarginStart(dp(8));
        header.addView(headerButton("Settings", R.drawable.animated_settings_gear, 100,
                this::showSettings), settingsLayout);
        panel.addView(new View(this), new LayoutParams(-1,0,1));
        display = new CalculatorDisplay(this);
        if (!wide) display.setGravity(Gravity.RIGHT | Gravity.BOTTOM);
        display.setAutoSizeTextTypeUniformWithConfiguration(10, 82, 1, TypedValue.COMPLEX_UNIT_SP);
        display.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        completedCalculation = label("", 28, getColor(R.color.calculator_expression_text));
        completedCalculation.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        completedCalculation.setPadding(0, 0, display.getPaddingRight(), 0);
        completedCalculation.setAutoSizeTextTypeUniformWithConfiguration(10, 28, 1,
                TypedValue.COMPLEX_UNIT_SP);
        completedCalculation.setVisibility(View.GONE);
        FrameLayout readout = new FrameLayout(this) {
            @Override protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
                super.onLayout(changed, left, top, right, bottom);
                if (completedCalculation.getVisibility() != View.VISIBLE) return;
                int height = completedCalculation.getMeasuredHeight();
                int numberTop = display.getBaseline() + Math.round(display.getPaint().ascent());
                int equationTop = Math.max(0, numberTop - height - dp(3));
                completedCalculation.layout(0, equationTop, getWidth(), equationTop + height);
                display.setPivotX(display.getWidth() - display.getPaddingRight());
                display.setPivotY(display.getBaseline());
            }
        };
        readout.addView(completedCalculation, new FrameLayout.LayoutParams(-1, dp(38)));
        readout.addView(display, new FrameLayout.LayoutParams(-1, -1));
        panel.addView(readout, new LayoutParams(-1, 0, 3));
        EqualsGlow equalsGlow = new EqualsGlow(root, orange);
        for (String line : KEYPAD_ROWS) {
            LinearLayout row = group(false);
            keys.addView(row, new LayoutParams(0, 0));
            for (String k : line.split(" ")) {
                boolean equal = k.equals("="), operator = "÷×−+".contains(k);
                boolean utility = line.startsWith("AC");
                int keyTextSize = operator || equal ? 35 : 28;
                TextView key = label(k, keyTextSize, equal ? black : operator ? accent : textColor);
                key.setAutoSizeTextTypeUniformWithConfiguration(10, keyTextSize, 1,
                        TypedValue.COMPLEX_UNIT_SP);
                int background = equal ? orange : getColor(operator ? R.color.calculator_operator_key
                        : utility ? R.color.calculator_utility_key : R.color.calculator_surface);
                surface(key, background, GradientDrawable.RECTANGLE);
                LayoutParams params = new LayoutParams(0,-1,1);
                int gap = dp(wide ? 3 : 5);
                params.setMargins(gap,gap,gap,gap);
                row.addView(key,params);
                if (k.equals("⌫")) {
                    backspaceButton = key;
                    key.setHapticFeedbackEnabled(false);
                    key.setContentDescription("Backspace");
                    key.setOnLongClickListener(v -> {
                        deleteDigit();
                        return true;
                    });
                }
                key.setOnClickListener(v -> {
                    vibrateKeypad();
                    if (equal && buttonAnimationsEnabled()) equalsGlow.play(v);
                    if (equal && calc.isOnePlusShortcut()) {
                        openShortcutWebsite();
                        return;
                    }
                    String record = calc.press(k);
                    if (record != null) {
                        history.add(0,record);
                        if (history.size() > 50) history.remove(50);
                        HistoryStore.save(this, history);
                    }
                    refresh();
                });
            }
        }
        setContentView(root);
        refresh();
    }

    void refresh() {
        String expression = calc.completedExpression();
        boolean showExpression = !expression.isEmpty();
        boolean reveal = showExpression && !expression.contentEquals(completedCalculation.getText());
        completedCalculation.setText(expression);
        completedCalculation.setVisibility(showExpression ? View.VISIBLE : View.GONE);
        int reserve = showExpression ? dp(41) : 0;
        if (display.getPaddingTop() != reserve) {
            display.setPadding(0, reserve, display.getPaddingRight(), 0);
        }
        display.showValue(calc.displayValue(), calc.showsCursor());

        if (!showExpression) {
            completedCalculation.animate().cancel();
            completedCalculation.setAlpha(1f);
            completedCalculation.setTranslationY(0f);
            display.resetAnswerAnimation();
        } else if (reveal && buttonAnimationsEnabled()) {
            completedCalculation.animate().cancel();
            completedCalculation.setAlpha(0f);
            completedCalculation.setTranslationY(dp(26));
            completedCalculation.animate().alpha(1f).translationY(0f).setDuration(300)
                    .setInterpolator(new DecelerateInterpolator()).start();
            display.popAnswer();
        }
    }

    private void showSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    void showHistory() {
        startActivityForResult(new Intent(this, HistoryActivity.class), HISTORY_REQUEST);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != HISTORY_REQUEST || result != RESULT_OK || data == null) return;
        String selected = data.getStringExtra(HistoryActivity.SELECTED);
        if (selected != null) {
            calc = new Calculator();
            calc.value = selected;
            calc.hasValue = true;
            refresh();
        }
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putSerializable("calc", calc);
    }
}
