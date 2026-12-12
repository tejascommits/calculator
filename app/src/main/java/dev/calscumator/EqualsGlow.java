package dev.calscumator;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;

final class EqualsGlow extends Drawable {
    static final float CORNER_FRACTION = 0.32f;

    private final ViewGroup host;
    private final float density;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF buttonBounds = new RectF();
    private final RectF ringBounds = new RectF();
    private final Path buttonOutline = new Path();
    private float cornerRadius;
    private float progress;
    private int opacity = 255;
    private ValueAnimator animation;

    EqualsGlow(ViewGroup host, int color) {
        this.host = host;
        density = host.getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.45f * density);
        paint.setColor(color);
    }

    void play(View button) {
        if (animation != null) animation.cancel();
        Rect position = new Rect(button.getLeft(), button.getTop(), button.getRight(), button.getBottom());
        // Measure the button at rest while its press animation is scaling it.
        host.offsetDescendantRectToMyCoords((View) button.getParent(), position);
        buttonBounds.set(position);
        cornerRadius = Math.min(position.width(), position.height()) * CORNER_FRACTION;
        buttonOutline.rewind();
        buttonOutline.addRoundRect(buttonBounds, cornerRadius, cornerRadius, Path.Direction.CW);
        int padding = (int) Math.ceil(15 * density);
        position.inset(-padding, -padding);
        setBounds(position);

        progress = 0f;
        host.getOverlay().add(this);
        animation = ValueAnimator.ofFloat(0f, 1f);
        animation.setDuration(440);
        animation.setInterpolator(new LinearInterpolator());
        animation.addUpdateListener(frame -> {
            progress = (float) frame.getAnimatedValue();
            invalidateSelf();
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                host.getOverlay().remove(EqualsGlow.this);
                animation = null;
            }
        });
        animation.start();
    }

    @Override public void draw(Canvas canvas) {
        int clip = canvas.save();
        canvas.clipOutPath(buttonOutline);
        float spread = (2f + 7f * progress) * density;
        float strength = (1f - progress) * Math.min(1f, 0.4f + 6f * progress);
        for (int layer = -5; layer <= 5; layer++) {
            float expansion = spread + layer * density * 0.9f;
            if (expansion < 0) continue;
            float falloff = 1f - Math.abs(layer) / 6f;
            paint.setAlpha(Math.round(opacity * 0.78f * strength * falloff * falloff));
            ringBounds.set(buttonBounds);
            ringBounds.inset(-expansion, -expansion);
            canvas.drawRoundRect(ringBounds, cornerRadius + expansion, cornerRadius + expansion, paint);
        }
        canvas.restoreToCount(clip);
    }

    @Override public void setAlpha(int alpha) {
        opacity = alpha;
        invalidateSelf();
    }

    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
