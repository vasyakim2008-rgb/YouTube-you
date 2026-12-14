package com.youtubeyou.app;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

public class PlayPauseAnimator {

    private float progress = 0f;
    private ValueAnimator animator;
    private final Paint paint =
        new Paint(Paint.ANTI_ALIAS_FLAG);

    public void animate(boolean playing, View view) {

        if (animator != null)
            animator.cancel();

        animator = ValueAnimator.ofFloat(
            progress, playing ? 1f : 0f);

        animator.setDuration(280);

        animator.setInterpolator(
            new AccelerateDecelerateInterpolator());

        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            view.invalidate();
        });

        animator.start();
    }

    private float mix(float a, float b) {
        return a + (b - a) * progress;
    }

    public void draw(Canvas canvas, float x,
                     float y, float size, int color) {

        canvas.save();
        canvas.translate(x - size / 2, y - size / 2);
        canvas.scale(size / 48f, size / 48f);

        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL_AND_STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);

        Path left = new Path();

        left.moveTo(mix(12, 11), 8);
        left.lineTo(mix(24, 20), mix(15, 8));
        left.lineTo(mix(24, 20), mix(33, 40));
        left.lineTo(mix(12, 11), 40);
        left.close();

        Path right = new Path();

        right.moveTo(mix(24, 28), mix(15, 8));
        right.lineTo(mix(38, 37), mix(23, 8));
        right.lineTo(mix(38, 37), mix(25, 40));
        right.lineTo(mix(24, 28), mix(33, 40));
        right.close();

        canvas.drawPath(left, paint);
        canvas.drawPath(right, paint);

        canvas.restore();
    }
}
