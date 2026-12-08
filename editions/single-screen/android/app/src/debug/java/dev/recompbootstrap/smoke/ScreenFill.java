package dev.recompbootstrap.smoke;

import java.util.Locale;

/**
 * Full-panel presentation without the old 16:9 overscan crop. The SurfaceView fills the
 * available display bounds, while its default buffer keeps the game's 16:9 frame size.
 * Android scales that complete frame into the panel instead of enlarging it past the edges.
 * Native-size mode remains available for the explicit private-trace switch.
 */
final class ScreenFill {
    static final String SETTING="settings/screen.txt",VISIBLE="private-trace/qol-screen-visible",NATIVE="private-trace/qol-fill-native";
    private ScreenFill(){}

    static boolean wanted(byte[] setting){
        return setting!=null && new String(setting,java.nio.charset.StandardCharsets.US_ASCII).trim().equals("fill");
    }

    /** Keep the view within the real panel bounds: no overscan and no centre crop. */
    static int[] layout(int w,int h,boolean fill){
        return new int[]{Math.max(1,w),Math.max(1,h)};
    }

    /** Default buffer preserves the original 16:9 game frame; native mode follows the panel. */
    static int[] buffer(int w,int h,boolean nativeSize){
        if(nativeSize)return new int[]{Math.max(1,w),Math.max(1,h)};
        if(w<1 || h<1)return new int[]{Math.max(1,w),Math.max(1,h)};
        final int m=Math.max(1,Math.min(w/16,h/9));
        return new int[]{16*m,9*m};
    }

    /** The complete frame is visible; HUD coordinates are not cropped or shrunk. */
    static float[] visible(int w,int h,boolean fill){
        return new float[]{1f,1f};
    }

    static String visibleText(float[] v){return String.format(Locale.ROOT,"%.4f %.4f\\n",v[0],v[1]);}
}
