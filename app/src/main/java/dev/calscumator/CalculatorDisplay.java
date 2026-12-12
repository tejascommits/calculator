package dev.calscumator;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

final class CalculatorDisplay extends TextView {
    private static final long BLINK_INTERVAL_MS = 500;
    private final Paint cursor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final OvershootInterpolator answerSpring = new OvershootInterpolator(2f);
    private final float density;
    private final Runnable blink = this::blinkCursor;
    private boolean editing;
    private boolean cursorVisible;
    private ValueAnimator answerAnimation;

    CalculatorDisplay(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        cursor.setColor(context.getColor(R.color.calculator_accent));
        setTextColor(context.getColor(R.color.calculator_text));
        setSingleLine();
        setHorizontallyScrolling(false);
        setIncludeFontPadding(false);
        setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        setPadding(0, 0, Math.round(10 * density), 0);
    }

    void showValue(String value, boolean editing) {
        setText(value);
        this.editing = editing;
        restartBlink();
    }

    void popAnswer() {
        resetAnswerAnimation();
        applyAnswerFrame(0f);
        answerAnimation = ValueAnimator.ofFloat(0f, 1f);
        answerAnimation.setDuration(440);
        answerAnimation.setStartDelay(45);
        answerAnimation.setInterpolator(new LinearInterpolator());
        answerAnimation.addUpdateListener(frame -> applyAnswerFrame((float) frame.getAnimatedValue()));
        answerAnimation.start();
    }

    void resetAnswerAnimation() {
        if (answerAnimation == null) return;
        answerAnimation.cancel();
        answerAnimation = null;
        applyAnswerFrame(1f);
    }

    private void applyAnswerFrame(float progress) {
        float spring = answerSpring.getInterpolation(progress);
        float scale = 0.78f + 0.22f * spring;
        setScaleX(scale);
        setScaleY(scale);
        setTranslationY((1f - spring) * 13f * density);
        setAlpha(Math.min(1f, progress * 4f));
    }

    private boolean canShowCursor() {
        return editing && isAttachedToWindow() && hasWindowFocus() && isShown();
    }

    private void restartBlink() {
        removeCallbacks(blink);
        cursorVisible = canShowCursor();
        if (cursorVisible && ValueAnimator.areAnimatorsEnabled()) {
            postDelayed(blink, BLINK_INTERVAL_MS);
        }
        invalidate();
    }

    private void blinkCursor() {
        if (!canShowCursor()) {
            cursorVisible = false;
        } else if (ValueAnimator.areAnimatorsEnabled()) {
            cursorVisible = !cursorVisible;
            postDelayed(blink, BLINK_INTERVAL_MS);
        } else {
            cursorVisible = true;
        }
        invalidate();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        restartBlink();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(blink);
        cursorVisible = false;
        resetAnswerAnimation();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!cursorVisible) return;
        float x = getWidth() - 3 * density;
        float halfWidth = density;
        float top = Math.max(0f, getBaseline() - getTextSize() * 0.84f);
        float bottom = Math.min(getHeight(), getBaseline() + getTextSize() * 0.15f);
        if (top < bottom) {
            canvas.drawRoundRect(x - halfWidth, top, x + halfWidth, bottom,
                    halfWidth, halfWidth, cursor);
        }
    }
}
