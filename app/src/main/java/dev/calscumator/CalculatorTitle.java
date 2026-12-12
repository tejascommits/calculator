package dev.calscumator;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

final class CalculatorTitle extends TextView {
    private final int accent;
    private final float density;
    private final Paint underline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float sweep;

    CalculatorTitle(Context context) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        accent = context.getColor(R.color.calculator_accent);
        underline.setColor(accent);
        underline.setStrokeWidth(1.5f * density);
        underline.setStrokeCap(Paint.Cap.ROUND);

        setText("CALCULATOR");
        setTextColor(context.getColor(R.color.calculator_text));
        setTypeface(getResources().getFont(R.font.playfair_display_regular));
        setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        setSingleLine();
        setHorizontallyScrolling(false);
        setIncludeFontPadding(false);
        setAutoSizeTextTypeUniformWithConfiguration(11, 20, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    ValueAnimator linkAnimation() {
        ValueAnimator animation = ValueAnimator.ofFloat(0f, 1f);
        animation.setDuration(290);
        animation.addUpdateListener(frame -> {
            sweep = (float) frame.getAnimatedValue();
            invalidate();
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                sweep = 0f;
                invalidate();
            }
        });
        return animation;
    }

    @Override protected void onDraw(Canvas canvas) {
        if (sweep <= 0f || sweep >= 1f || getLayout() == null) {
            super.onDraw(canvas);
            return;
        }

        float left = getLayout().getLineLeft(0);
        float right = getLayout().getLineRight(0);
        float width = right - left;
        float band = Math.max(12f * density, width * 0.22f);
        float center = left - band + (width + 2f * band) * sweep;
        int textColor = getCurrentTextColor();
        getPaint().setShader(new LinearGradient(center - band, 0f, center + band, 0f,
                new int[]{textColor, accent, textColor}, null, Shader.TileMode.CLAMP));
        super.onDraw(canvas);
        getPaint().setShader(null);

        float y = Math.min(getHeight() - 3f * density, getBaseline() + 5f * density);
        underline.setAlpha(Math.round(220 * Math.min(1f, sweep * 6f)
                * Math.min(1f, (1f - sweep) * 5f)));
        canvas.drawLine(left, y, left + width * sweep, y, underline);
    }
}
