package org.openxray;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Lazy-loaded zero-allocation bitmap atlas for the custom generated S.T.A.L.K.E.R.
 * tactical RPG HUD icons bundled under assets/stalker_icons/.
 */
public final class StalkerIconAtlas {
    private static final String ASSET_DIR = "stalker_icons/";

    private final Map<String, Bitmap> icons = new HashMap<>();
    private boolean loaded = false;

    private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF dst = new RectF();
    private final ColorFilter pressedGlowFilter = new LightingColorFilter(0xFFFFF4CC, 0x002A1E00);

    public void ensureLoaded(Context ctx) {
        if (loaded || ctx == null) return;
        loaded = true;
        AssetManager am = ctx.getAssets();
        load(am, "fire", "ic_fire.png");
        load(am, "aim", "ic_aim.png");
        load(am, "reload", "ic_reload.png");
        load(am, "interact", "ic_interact.png");
        load(am, "bolt", "ic_bolt.png");
        load(am, "weapon", "ic_weapon.png");
        load(am, "jump", "ic_jump.png");
        load(am, "sprint", "ic_sprint.png");
        load(am, "crouch", "ic_crouch.png");
        load(am, "lean_left", "ic_lean_left.png");
        load(am, "lean_right", "ic_lean_right.png");
        load(am, "torch", "ic_torch.png");
        load(am, "medkit", "ic_medkit.png");
        load(am, "bandage", "ic_bandage.png");
        load(am, "inventory", "ic_inventory.png");
        load(am, "pda", "ic_pda.png");
        load(am, "menu", "ic_menu.png");
        load(am, "cursor", "ic_cursor.png");
    }

    private void load(AssetManager am, String key, String filename) {
        try (InputStream in = am.open(ASSET_DIR + filename)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opts);
            if (bmp != null) icons.put(key, bmp);
        } catch (Exception ignored) {
        }
    }

    public static String iconKeyForButton(String id) {
        if (id == null) return null;
        switch (id) {
            case "lmb_main":
            case "lmb_left":  return "fire";
            case "rmb_main":  return "aim";
            case "r":         return "reload";
            case "f":         return "interact";
            case "ammo":      return "weapon";
            case "gl":        return "bolt";
            case "jump":      return "jump";
            case "crouch":    return "crouch";
            case "shift":     return "crouch";
            case "sprint":    return "sprint";
            case "q":         return "lean_left";
            case "e":         return "lean_right";
            case "medkit":    return "medkit";
            case "bandage":   return "bandage";
            case "wpn_6":     return "bolt";
            case "esc":       return "menu";
            case "inv":       return "inventory";
            case "pda":       return "pda";
            case "torch":     return "torch";
            case "qsave":     return "cursor";
            case "qload":     return "reload";
            default:          return null;
        }
    }

    public boolean drawForButton(Canvas c, float cx, float cy, float halfSize,
                                 String buttonId, boolean pressed, float opacity) {
        String key = iconKeyForButton(buttonId);
        if (key == null) return false;
        Bitmap bmp = icons.get(key);
        if (bmp == null || bmp.isRecycled()) return false;

        dst.set(cx - halfSize, cy - halfSize, cx + halfSize, cy + halfSize);
        int alpha = Math.max(24, Math.min(255, Math.round((pressed ? 255f : 238f) * opacity)));
        bmpPaint.setAlpha(alpha);
        bmpPaint.setColorFilter(pressed ? pressedGlowFilter : null);
        c.drawBitmap(bmp, null, dst, bmpPaint);
        bmpPaint.setColorFilter(null);
        return true;
    }
}
