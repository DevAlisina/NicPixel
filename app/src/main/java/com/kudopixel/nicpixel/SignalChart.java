package com.kudopixel.nicpixel;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.List;
import com.google.android.material.color.MaterialColors;

final class SignalChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private List<Integer> samples = java.util.Collections.emptyList();
    SignalChart(Context context) { super(context); setContentDescription("Recent registered cell signal measurements"); }
    void setSamples(List<Integer> values) { samples = new java.util.ArrayList<>(values); invalidate(); }
    private final java.util.Map<Integer, List<Integer>> lines = new java.util.LinkedHashMap<>();
    void setLines(java.util.Map<Integer, List<Integer>> values) {
        lines.clear();
        for (java.util.Map.Entry<Integer, List<Integer>> entry : values.entrySet())
            lines.put(entry.getKey(), new java.util.ArrayList<>(entry.getValue()));
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float left = 48*density, right = getWidth()-12*density, top = 12*density, bottom = getHeight()-20*density;
        int foreground = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface);
        paint.setTextSize(11*density); paint.setStrokeWidth(density);
        for (int db = -140; db <= -40; db += 20) {
            float y = bottom - (db+140)/100f*(bottom-top);
            paint.setColor(foreground); paint.setAlpha(160); canvas.drawText(Integer.toString(db), 4*density, y+4*density, paint);
            paint.setAlpha(35); canvas.drawLine(left,y,right,y,paint);
        }
        if (lines.isEmpty()) {
            drawSeries(canvas, samples, MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary), left, right, top, bottom, density);
        } else {
            for (java.util.Map.Entry<Integer, List<Integer>> entry : lines.entrySet())
                drawSeries(canvas, entry.getValue(), entry.getKey(), left, right, top, bottom, density);
        }
    }
    private void drawSeries(Canvas canvas, List<Integer> samples, int color, float left, float right, float top, float bottom, float density) {
        paint.setColor(color);
        paint.setStrokeWidth(2*density);
        float px=0, py=0;
        boolean previous = false;
        for (int i=0;i<samples.size();i++) {
            if (samples.get(i) == null) { previous = false; continue; }
            float x=left+(right-left)*i/Math.max(1,samples.size()-1);
            float y=bottom-(Math.max(-140,Math.min(-40,samples.get(i)))+140)/100f*(bottom-top);
            if(previous) canvas.drawLine(px,py,x,y,paint);
            canvas.drawCircle(x,y,2*density,paint); px=x;py=y; previous=true;
        }
    }
}
