package dev.recompbootstrap.smoke;

import java.util.Locale;

/**
 * qol-fill (owner 2026-10-25: "I know the fold still does not have a fill screen option"; Settings > Display > Screen, settings/screen.txt
 * "fill"): full-panel geometry. The SurfaceView and its buffer use the available panel bounds directly; no 16:9 overscan,
 * no centre crop, and no artificial zoom. This follows the device's live landscape aspect ratio (20:9 on an iQOO Neo 7 Pro)
 * and also adapts to split-screen, fold and inset changes. The visible fraction remains 1:1 because the complete surface is visible.
 * The game renderer receives the real available width and height and can size its viewport to that surface.
 */
final class ScreenFill {
    static final String SETTING="settings/screen.txt",VISIBLE="private-trace/qol-screen-visible",NATIVE="private-trace/qol-fill-native";
    private ScreenFill(){}

    /** Fill was chosen: the setting file's word is "fill" (anything else, or no file, is Fit). */
    static boolean wanted(byte[] setting){
        return setting!=null && new String(setting,java.nio.charset.StandardCharsets.US_ASCII).trim().equals("fill");
    }
    /** The SurfaceView size follows the actual available panel bounds; never overscan or crop. */
    static int[] layout(int w,int h,boolean fill){
        return new int[]{Math.max(1,w),Math.max(1,h)};
    }
    /** Match the buffer to the same panel bounds so the native surface gets the device's actual aspect ratio. */
    static int[] buffer(int w,int h,boolean nativeSize){
        return new int[]{Math.max(1,w),Math.max(1,h)};
    }
    /** No part of the panel-sized surface is cropped. */
    static float[] visible(int w,int h,boolean fill){
        return new float[]{1f,1f};
    }
    /** The line the library reads (qol_hud_fit.h parseVisible: "vx vy"). */
    static String visibleText(float[] v){return String.format(Locale.ROOT,"%.4f %.4f\n",v[0],v[1]);}
}
