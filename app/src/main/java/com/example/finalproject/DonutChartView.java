package com.example.finalproject;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

public class DonutChartView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final int[] values = new int[4]; // present, absent, late, unmarked
    private final int[] colors = {R.color.status_present, R.color.status_absent,
            R.color.status_late, R.color.status_none};

    public DonutChartView(Context context) { super(context); }
    public DonutChartView(Context context, AttributeSet attrs) { super(context, attrs); }

    public void setValues(int present, int absent, int late, int unmarked) {
        values[0] = Math.max(0, present);
        values[1] = Math.max(0, absent);
        values[2] = Math.max(0, late);
        values[3] = Math.max(0, unmarked);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float size = Math.min(getWidth(), getHeight());
        float stroke = 22f * density;
        float inset = stroke / 2f + 3f * density;
        float left = (getWidth() - size) / 2f;
        float top = (getHeight() - size) / 2f;
        bounds.set(left + inset, top + inset, left + size - inset, top + size - inset);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        int total = 0;
        for (int value : values) total += value;
        if (total == 0) {
            paint.setColor(ContextCompat.getColor(getContext(), R.color.status_none_fill));
            canvas.drawArc(bounds, 0, 360, false, paint);
        } else {
            float start = -90f;
            for (int i = 0; i < values.length; i++) {
                if (values[i] == 0) continue;
                float sweep = 360f * values[i] / total;
                paint.setColor(ContextCompat.getColor(getContext(), colors[i]));
                canvas.drawArc(bounds, start + 2f, Math.max(0, sweep - 4f), false, paint);
                start += sweep;
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.canvas_dark));
        paint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
        paint.setTextSize(29f * density);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        int rate = total == 0 ? 0 : Math.round(100f * (values[0] + values[2]) / total);
        canvas.drawText(rate + "%", centerX, centerY + 2f * density, paint);
        paint.setTypeface(android.graphics.Typeface.DEFAULT);
        paint.setTextSize(11f * density);
        paint.setColor(ContextCompat.getColor(getContext(), R.color.canvas_text_light));
        canvas.drawText("attendance", centerX, centerY + 21f * density, paint);
    }
}
