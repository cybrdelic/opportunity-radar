package com.cybrdelic.opportunity;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import java.util.HashMap;
import java.util.Map;

/**
 * Renders a real Material Icons glyph (bundled font) by name. Keeps the old
 * Icon(name,color) API so every call site is unchanged — no more hand-drawn paths.
 */
public final class Icon extends Drawable {
    private static Typeface FONT;
    private static final Map<String, String> G = new HashMap<>();
    static {
        G.put("bolt", "\ue8f9");          // work (gig)
        G.put("bug", "\ue868");           // bug_report
        G.put("code", "\ue86f");          // code (oss bounty)
        G.put("bookmark", "\ue867");      // bookmark_border
        G.put("bookmark-fill", "\ue866"); // bookmark
        G.put("close", "\ue5cd");         // close
        G.put("external", "\ue89e");      // open_in_new
        G.put("refresh", "\ue5d5");       // refresh
        G.put("sliders", "\ue429");       // tune (filters)
        G.put("layers", "\ue53b");        // layers (sources)
        G.put("back", "\ue5c4");          // arrow_back
        G.put("plus", "\ue145");          // add
        G.put("spark", "\ue65f");         // auto_awesome (new)
        G.put("clock", "\ue8b5");         // schedule
        G.put("cash", "\ue227");          // attach_money
        G.put("search", "\ue8b6");        // search
        G.put("eye", "\ue8f4");           // visibility
        G.put("chart", "\ue26b");         // bar_chart
        G.put("trending", "\ue8e5");      // trending_up
        G.put("business", "\ue0af");      // business (company)
        G.put("place", "\ue55f");         // place (location)
        G.put("share", "\ue80d");         // share
        G.put("copy", "\ue14d");          // content_copy
        G.put("check", "\ue5ca");         // check
        G.put("check-circle", "\ue86c");  // check_circle
        G.put("undo", "\ue166");          // undo
        G.put("radar", "\ue9e4");         // track_changes / radar
        G.put("tag", "\ue54e");           // local_offer / skills
        G.put("send", "\ue163");          // send / applied
        G.put("star", "\ue838");          // star
        G.put("trash", "\ue872");         // delete_outline
        G.put("settings", "\ue8b8");      // settings gear
        G.put("person", "\ue7fd");        // person (profile)
        G.put("doc", "\ue873");           // description (resume)
        G.put("link", "\ue157");          // link
        G.put("shield", "\ue8e8");        // verified_user (ATS/AI check)
        G.put("upload", "\ue2c6");        // cloud/file upload
    }
    private static final String DEFAULT = "\ue061"; // fiber_manual_record (dot)

    public static void init(Context c) {
        if (FONT == null) {
            try { FONT = Typeface.createFromAsset(c.getAssets(), "MaterialIcons-Regular.ttf"); }
            catch (Exception e) { FONT = Typeface.DEFAULT; }
        }
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String glyph;
    private int intrinsic = -1;

    public Icon(String name, int color) {
        glyph = G.containsKey(name) ? G.get(name) : DEFAULT;
        p.setColor(color);
        p.setTextAlign(Paint.Align.CENTER);
        if (FONT != null) p.setTypeface(FONT);
        p.setSubpixelText(true);
    }

    // API-compat no-ops / setters
    public Icon density(float d) { return this; }
    public Icon weight(float dp) { return this; }
    public Icon size(int px) { this.intrinsic = px; return this; }
    public int getIntrinsicWidth() { return intrinsic; }
    public int getIntrinsicHeight() { return intrinsic; }

    public void setColor(int color) { p.setColor(color); invalidateSelf(); }

    public void draw(Canvas c) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) return;
        if (FONT != null && p.getTypeface() != FONT) p.setTypeface(FONT);
        float size = Math.min(b.width(), b.height());
        p.setTextSize(size);
        float cx = b.exactCenterX();
        float cy = b.exactCenterY() - (p.descent() + p.ascent()) / 2f;
        c.drawText(glyph, cx, cy, p);
    }

    public void setAlpha(int a) { p.setAlpha(a); }
    public void setColorFilter(ColorFilter cf) { p.setColorFilter(cf); }
    public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
