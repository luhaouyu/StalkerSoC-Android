package org.openxray;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Translucent RPG Glass Touch HUD Theme for S.T.A.L.K.E.R.: Shadow of Chernobyl.
 * Matches our Silent Hill Collection RPG Glass visual language (translucent obsidian glass
 * discs, hairline filigree double-rings, 4 cardinal RPG diamond pips, luminous gold/Zone
 * press aura, and ultra-translucent floating-orb analog stick with directional glow arc)
 * with zero per-frame object allocations.
 */
public final class StalkerRpgTheme {
    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF tmp = new RectF();
    private static final Path path = new Path();

    static {
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
    }

    private StalkerRpgTheme() {}

    public static int withAlpha(int rgb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (rgb & 0x00FFFFFF) | (a << 24);
    }

    private static void drawDiamond(Canvas c, float cx, float cy, float r, Paint p) {
        path.reset();
        path.moveTo(cx, cy - r);
        path.lineTo(cx + r, cy);
        path.lineTo(cx, cy + r);
        path.lineTo(cx - r, cy);
        path.close();
        c.drawPath(path, p);
    }

    /**
     * Picks a subtle category rim accent color so key tactical controls stay instantly
     * scannable in dark Zone firefights while keeping the clean translucent RPG Glass look.
     */
    public static int accentRgbForButton(String id) {
        if (id == null) return 0xF1F5F9;
        switch (id) {
            case "lmb_main":
            case "lmb_left": return 0xFBBF24; // Warm Amber Fire
            case "rmb_main": return 0x38BDF8; // Tactical Cyan Scope
            case "medkit":   return 0xF87171; // Medical Coral
            case "bandage":  return 0x34D399; // Bio Emerald
            case "q":
            case "e":        return 0xC4B5FD; // Lean Violet
            case "torch":
            case "pda":      return 0x86EFAC; // Zone Radar Green
            default:
                if (id.startsWith("wpn_") || "ammo".equals(id) || "gl".equals(id)) {
                    return 0xFDE68A; // Weapon Slot Gold
                }
                return 0xF1F5F9; // Frosted Pearl
        }
    }

    /**
     * Short subtle sub-caption underneath the generated icon so new players still know
     * every tactical hotkey at a glance without cluttering the circle.
     */
    public static String shortCaptionForButton(String id, String fallbackLabel) {
        if (id == null) return fallbackLabel;
        switch (id) {
            case "lmb_main":
            case "lmb_left": return "FIRE";
            case "rmb_main": return "AIM";
            case "r":        return "RLD";
            case "f":        return "USE";
            case "ammo":     return "AMMO";
            case "gl":       return "GL";
            case "jump":     return "JMP";
            case "crouch":   return "CRH";
            case "shift":    return "LOW";
            case "sprint":   return "RUN";
            case "q":        return "Q";
            case "e":        return "E";
            case "medkit":   return "MED";
            case "bandage":  return "BND";
            case "esc":      return "MENU";
            case "inv":      return "INV";
            case "pda":      return "PDA";
            case "torch":    return "LGT";
            case "qsave":    return "SAVE";
            case "qload":    return "LOAD";
            default:         return fallbackLabel;
        }
    }

    /**
     * Translucent Frosted RPG Glass Circular Skill Button with double filigree ring,
     * 4 cardinal diamond ornaments, luminous press halo, and custom generated STALKER icon.
     */
    public static void drawRpgButton(Canvas c, float cx, float cy, float r,
                                     String buttonId, String fallbackLabel,
                                     StalkerIconAtlas atlas,
                                     boolean pressed, boolean selectedForEdit, float opacity) {
        final int accent = accentRgbForButton(buttonId);

        // Luminous warm-gold / accent press aura
        if (pressed) {
            fill.setColor(withAlpha(0xFDE68A, Math.round(0x2A * opacity)));
            c.drawCircle(cx, cy, r * 1.18f, fill);
            fill.setColor(withAlpha(0xFFFFFF, Math.round(0x1E * opacity)));
            c.drawCircle(cx, cy, r * 1.07f, fill);
        }

        // Translucent dark-obsidian glass disc
        fill.setColor(withAlpha(pressed ? 0x2A2214 : 0x0A0E16, Math.round((pressed ? 0x9E : 0x62) * opacity)));
        c.drawCircle(cx, cy, r, fill);

        // Soft inner skill-orb radiance behind icon
        fill.setColor(withAlpha(pressed ? 0xFDE68A : accent, Math.round((pressed ? 0x30 : 0x16) * opacity)));
        c.drawCircle(cx, cy, r * 0.70f, fill);

        // Top glass crescent specular sheen
        tmp.set(cx - r * 0.86f, cy - r * 0.86f, cx + r * 0.86f, cy + r * 0.86f);
        stroke.setStrokeWidth(Math.max(1.1f, r * 0.036f));
        stroke.setColor(withAlpha(0xFFFFFF, Math.round((pressed ? 0x80 : 0x3E) * opacity)));
        c.drawArc(tmp, -148f, 116f, false, stroke);

        // Hairline inner RPG filigree ring
        stroke.setStrokeWidth(Math.max(0.9f, r * 0.022f));
        stroke.setColor(withAlpha(pressed ? 0xFDE68A : accent, Math.round((pressed ? 0xAA : 0x42) * opacity)));
        c.drawCircle(cx, cy, r * 0.83f, stroke);

        // Crisp outer frosted pearl / accent border
        stroke.setStrokeWidth(Math.max(1.5f, r * (selectedForEdit ? 0.082f : (pressed ? 0.056f : 0.038f))));
        stroke.setColor(selectedForEdit ? 0xFFFFD43B
                : withAlpha(pressed ? 0xFEF08A : accent, Math.round((pressed ? 0xFF : 0xBC) * opacity)));
        c.drawCircle(cx, cy, r, stroke);

        // 4 delicate cardinal RPG diamond pips along outer ring
        float pipR = Math.max(1.6f, r * 0.066f);
        fill.setColor(selectedForEdit ? 0xFFFFD43B
                : withAlpha(pressed ? 0xFEF08A : 0xF8FAFC, Math.round((pressed ? 0xFF : 0xC2) * opacity)));
        drawDiamond(c, cx, cy - r, pipR, fill);
        drawDiamond(c, cx, cy + r, pipR, fill);
        drawDiamond(c, cx - r, cy, pipR, fill);
        drawDiamond(c, cx + r, cy, pipR, fill);

        // Draw custom generated STALKER icon if mapped; otherwise crisp weapon/slot number
        boolean hasIcon = atlas != null && atlas.drawForButton(c, cx, cy - r * 0.08f, r * 0.58f, buttonId, pressed, opacity);
        if (hasIcon) {
            String cap = shortCaptionForButton(buttonId, fallbackLabel);
            if (cap != null && !cap.isEmpty() && r >= 22f) {
                float lts = Math.max(8f, r * 0.22f);
                text.setTextSize(lts);
                text.setColor(withAlpha(pressed ? 0xFEF08A : 0xE2E8F0, Math.round((pressed ? 0xFF : 0xB8) * opacity)));
                c.drawText(cap, cx, cy + r * 0.72f, text);
            }
        } else {
            String lbl = fallbackLabel != null ? fallbackLabel : "";
            float ts = r * (lbl.length() > 3 ? 0.36f : (lbl.length() > 1 ? 0.48f : 0.68f));
            text.setTextSize(ts);
            text.setColor(withAlpha(pressed ? 0xFFFFFBEB : 0xFFF8FAFC, Math.round((pressed ? 0xFF : 0xF0) * opacity)));
            c.drawText(lbl, cx, cy + ts * 0.35f, text);
        }
    }

    /**
     * Ultra-Translucent Action-RPG Analog Stick:
     * Airy see-through veil, concentric inner guide ring, delicate pearl rim, 4 cardinal
     * RPG diamond ticks lighting up gold with movement, dynamic directional glow arc, and
     * translucent frosted-glass floating thumb orb.
     */
    public static void drawRpgStick(Canvas c, float cx, float cy, float wellR,
                                    float tiltX, float tiltY,
                                    boolean active, boolean selectedForEdit, float opacity) {
        // Ultra-translucent outer veil so the Zone stays clearly visible
        fill.setColor(withAlpha(0x0A0E16, Math.round((active ? 0x30 : 0x18) * opacity)));
        c.drawCircle(cx, cy, wellR, fill);

        // Faint inner concentric ring
        stroke.setStrokeWidth(Math.max(0.9f, wellR * 0.015f));
        stroke.setColor(withAlpha(0xFFFFFF, Math.round((active ? 0x32 : 0x1A) * opacity)));
        c.drawCircle(cx, cy, wellR * 0.58f, stroke);

        // Delicate thin outer pearl border
        stroke.setStrokeWidth(Math.max(1.3f, wellR * (selectedForEdit ? 0.052f : (active ? 0.030f : 0.022f))));
        stroke.setColor(selectedForEdit ? 0xFFFFD43B
                : withAlpha(active ? 0xF8FAFC : 0xE2E8F0, Math.round((active ? 0xC4 : 0x72) * opacity)));
        c.drawCircle(cx, cy, wellR, stroke);

        // 4 cardinal RPG compass diamonds along inner edge
        float tickDist = wellR * 0.84f;
        float tickR = Math.max(2.0f, wellR * 0.045f);
        boolean hiN = active && tiltY < -0.22f;
        boolean hiS = active && tiltY >  0.22f;
        boolean hiW = active && tiltX < -0.22f;
        boolean hiE = active && tiltX >  0.22f;
        fill.setColor(withAlpha(hiN ? 0xFEF08A : 0xFFFFFF, Math.round((hiN ? 0xF2 : 0x56) * opacity)));
        drawDiamond(c, cx, cy - tickDist, hiN ? tickR * 1.25f : tickR, fill);
        fill.setColor(withAlpha(hiS ? 0xFEF08A : 0xFFFFFF, Math.round((hiS ? 0xF2 : 0x56) * opacity)));
        drawDiamond(c, cx, cy + tickDist, hiS ? tickR * 1.25f : tickR, fill);
        fill.setColor(withAlpha(hiW ? 0xFEF08A : 0xFFFFFF, Math.round((hiW ? 0xF2 : 0x56) * opacity)));
        drawDiamond(c, cx - tickDist, cy, hiW ? tickR * 1.25f : tickR, fill);
        fill.setColor(withAlpha(hiE ? 0xFEF08A : 0xFFFFFF, Math.round((hiE ? 0xF2 : 0x56) * opacity)));
        drawDiamond(c, cx + tickDist, cy, hiE ? tickR * 1.25f : tickR, fill);

        // Dynamic directional glow arc tracking exact thumb angle
        float mag = (float) Math.hypot(tiltX, tiltY);
        if (active && mag > 0.14f) {
            float deg = (float) Math.toDegrees(Math.atan2(tiltY, tiltX));
            tmp.set(cx - wellR, cy - wellR, cx + wellR, cy + wellR);
            stroke.setStrokeWidth(Math.max(3.6f, wellR * 0.072f));
            stroke.setColor(withAlpha(0xFDE68A, Math.round(0x48 * Math.min(1f, mag) * opacity)));
            c.drawArc(tmp, deg - 36f, 72f, false, stroke);

            stroke.setStrokeWidth(Math.max(1.8f, wellR * 0.036f));
            stroke.setColor(withAlpha(0xFFFBEB, Math.round(0xEE * Math.min(1f, mag) * opacity)));
            c.drawArc(tmp, deg - 28f, 56f, false, stroke);
        }

        // Translucent frosted-glass floating thumb orb
        float capR = wellR * 0.34f;
        float capX = cx + tiltX * wellR * 0.62f;
        float capY = cy + tiltY * wellR * 0.62f;

        if (active) {
            fill.setColor(withAlpha(0xFDE68A, Math.round(0x24 * opacity)));
            c.drawCircle(capX, capY, capR * 1.26f, fill);
        }

        fill.setColor(withAlpha(active ? 0xFFFBEB : 0xFFFFFF, Math.round((active ? 0x4C : 0x2C) * opacity)));
        c.drawCircle(capX, capY, capR, fill);

        stroke.setStrokeWidth(Math.max(1.4f, capR * 0.085f));
        stroke.setColor(withAlpha(active ? 0xFEF08A : 0xFFFFFF, Math.round((active ? 0xF5 : 0xB0) * opacity)));
        c.drawCircle(capX, capY, capR, stroke);

        // Top-left glass specular crescent + soft inner ring
        tmp.set(capX - capR * 0.72f, capY - capR * 0.72f, capX + capR * 0.72f, capY + capR * 0.72f);
        stroke.setStrokeWidth(Math.max(1.0f, capR * 0.055f));
        stroke.setColor(withAlpha(0xFFFFFF, Math.round((active ? 0xBE : 0x76) * opacity)));
        c.drawArc(tmp, -148f, 82f, false, stroke);

        stroke.setStrokeWidth(Math.max(0.9f, capR * 0.042f));
        stroke.setColor(withAlpha(0xFFFFFF, Math.round((active ? 0x68 : 0x3C) * opacity)));
        c.drawCircle(capX, capY, capR * 0.44f, stroke);
    }
}
