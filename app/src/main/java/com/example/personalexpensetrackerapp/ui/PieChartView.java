package com.example.personalexpensetrackerapp.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.personalexpensetrackerapp.R;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PieChartView extends View {

    public static class PieSlice {
        public final String label;
        public final double value;
        public final int color;
        public float sweepAngle;
        public float percentage;

        public PieSlice(String label, double value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private final List<PieSlice> slices = new ArrayList<>();
    private double totalValue = 0;

    private Paint arcPaint;
    private Paint centerTextPaint;
    private Paint centerLabelPaint;
    private Paint centerCirclePaint;
    private RectF arcBounds = new RectF();

    private float animationProgress = 1.0f;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.getDefault());

    public PieChartView(Context context) {
        super(context);
        init();
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PieChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        currencyFormat.setMinimumFractionDigits(0);
        currencyFormat.setMaximumFractionDigits(0);

        arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        arcPaint.setStyle(Paint.Style.STROKE);

        centerCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerCirclePaint.setStyle(Paint.Style.FILL);
        centerCirclePaint.setColor(ContextCompat.getColor(getContext(), R.color.chart_center_circle));

        centerTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerTextPaint.setColor(ContextCompat.getColor(getContext(), R.color.onSurface));
        centerTextPaint.setTextAlign(Paint.Align.CENTER);
        centerTextPaint.setFakeBoldText(true);
        centerTextPaint.setTypeface(android.graphics.Typeface.create("sans-serif-black", android.graphics.Typeface.BOLD));
        centerTextPaint.setLetterSpacing(-0.02f);

        centerLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        centerLabelPaint.setColor(ContextCompat.getColor(getContext(), R.color.secondary));
        centerLabelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<PieSlice> newSlices, double total) {
        this.slices.clear();
        this.totalValue = total;

        if (newSlices != null && total > 0) {
            for (PieSlice slice : newSlices) {
                slice.percentage = (float) ((slice.value / total) * 100);
                slice.sweepAngle = (float) ((slice.value / total) * 360f);
                this.slices.add(slice);
            }
        }

        // Start smooth sweep animation
        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            animationProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float size = Math.min(w, h);
        float strokeWidth = size * 0.16f; // Thickness of the donut ring
        arcPaint.setStrokeWidth(strokeWidth);

        float padding = strokeWidth / 2f + 16f;
        float left = (w - size) / 2f + padding;
        float top = (h - size) / 2f + padding;
        float right = (w + size) / 2f - padding;
        float bottom = (h + size) / 2f - padding;
        arcBounds.set(left, top, right, bottom);

        centerTextPaint.setTextSize(size * 0.10f);
        centerLabelPaint.setTextSize(size * 0.055f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;

        if (slices.isEmpty() || totalValue <= 0) {
            // Draw empty gray ring
            arcPaint.setColor(ContextCompat.getColor(getContext(), R.color.chart_empty_track));
            canvas.drawArc(arcBounds, 0, 360, false, arcPaint);

            canvas.drawText("No Expense", centerX, centerY - (centerLabelPaint.descent() + centerLabelPaint.ascent()) / 2f - 12f, centerLabelPaint);
            canvas.drawText("₨ 0", centerX, centerY - (centerTextPaint.descent() + centerTextPaint.ascent()) / 2f + 18f, centerTextPaint);
            return;
        }

        float currentAngle = -90f; // Start at top (12 o'clock)
        float maxSweepAllowed = 360f * animationProgress;
        float accumulatedSweep = 0f;

        for (PieSlice slice : slices) {
            if (accumulatedSweep >= maxSweepAllowed) break;

            float sweep = slice.sweepAngle;
            if (accumulatedSweep + sweep > maxSweepAllowed) {
                sweep = maxSweepAllowed - accumulatedSweep;
            }

            arcPaint.setColor(slice.color);
            // Draw arc with tiny gap between slices for sleek modern feel
            float gap = slices.size() > 1 ? 2.5f : 0f;
            float actualSweep = Math.max(0.5f, sweep - gap);
            canvas.drawArc(arcBounds, currentAngle + gap / 2f, actualSweep, false, arcPaint);

            currentAngle += sweep;
            accumulatedSweep += sweep;
        }

        // Center text (Total Spent)
        String label = "Total Spent";
        String valueStr = "₨ " + currencyFormat.format(totalValue);

        float labelY = centerY - 14f;
        float valueY = centerY + centerTextPaint.getTextSize() / 2f + 4f;

        canvas.drawText(label, centerX, labelY, centerLabelPaint);
        canvas.drawText(valueStr, centerX, valueY, centerTextPaint);
    }
}
