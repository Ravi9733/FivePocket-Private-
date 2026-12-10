package dev.recompbootstrap.smoke;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menu revamp M6a (local-analysis/update-1/menu-revamp/M6-NOTES.md): the launcher's Play tab drawn as the game's own Enhanced landing
 * (reference/enhanced-landing.webp, 1024 x 576; every number is the template's times 1.875), from the same MenuScenes.Page as before -
 * today's navigation and content: a black top bar with our tabs as the template's tab boxes (the active one a light box), the hero band
 * (the disc's art; the highlighted item's name as the title, its state text as the paragraph), the tile row = the Play tab's items
 * (the highlighted one framed), the hint line, and the prompt strip on the black ground. Faces measured on the template (E-F2): tabs,
 * paragraph and hint Chalet London; the title and the tile captions Chalet Comprimé. Pure Java.
 */
final class LandingScenes {
    private LandingScenes() { }

    static float t(float templatePx) {
        return EnhancedScenes.t(templatePx);
    }

    static final float BAR_H = t(65.5f), TAB_LEFT = t(52f), TAB_TOP = t(29f), TAB_H = t(19.97f), TAB_PAD = t(12f), TAB_GAP = t(2f);
    static final float HERO_TOP = BAR_H, HERO_BOTTOM = t(404.5f), TEXT_LEFT = t(66f), TEXT_W = t(470f);
    static final float TITLE_BASE = t(150f), PARA_BASE = t(180f), PARA_PITCH = t(17.5f), TAB_BASE = t(44.8f), HINT_BASE = t(532f);
    static final float TILE_TOP = t(414f), TILE_W = t(190f), TILE_H = t(108f), TILE_PITCH = t(195f), TILE_LEFT = t(66f), FRAME = t(3.5f);
    static final float CAPTION_PAD = t(12f), CAPTION_BASE = TILE_TOP + TILE_H - t(11f) + t(0.5f);
    /** Sizes (template px x 1.875), E-F2: tabs 13.3, title 27.4 (condensed), paragraph and hint 12.8, captions 15.75 (condensed). */
    static final float TAB_PX = t(13.3f), TITLE_PX = t(39f), PARA_PX = t(15f), CAPTION_PX = t(17.5f);
    static final int PARA_LINES = 9, MAX_TILES = 5, MAX_TILES_LOCKED = 6;
    static final int BLACK = 0xFF080A0F, WHITE = 0xFFF3F4F6, GROUND = 0xFF171B22, DIMMED = 0x99000000;

    static Scene build(MenuScenes.Page page, Scene.Measure measure) {
        return build(page, measure, MenuLayout.H, false);
    }

    /**
     * 2026-11-17 (owner: "play, settings, controller and about does not scale correctly. fix this as I have previously"): the landing in a
     * panel 1920 wide and panelH high, like the list tabs (EnhancedScenes.build): the top tab bar is EnhancedScenes.tabBar, the same code,
     * size, faces and place on every tab, never moved or scaled; below it the landing moves down by half the extra height as the list
     * tabs' frame does (their prompt chip and ours stand at the same place), the hero band growing to meet it. touchIcons: the prompts as
     * the X / check icons (a touch screen without a gamepad), the list tabs' rule.
     */
    static Scene build(MenuScenes.Page page, Scene.Measure measure, int panelH, boolean touchIcons) {
        if (page.alert != null) return EnhancedScenes.build(page, measure, panelH, 1f, touchIcons);   // 1.3.0 reship: questions in the Enhanced frame (SPEC §125)
        Scene scene = new Scene();
        scene.fill(BLACK);
        boolean game = measure.gameFont();
        int face = game ? Scene.GAME : Scene.REGULAR, cond = game ? Scene.GAME_COND : Scene.REGULAR;
        scene.layer(Scene.CHROME);
        // Cinematic Los Santos-inspired poster art is drawn into the scene itself, so the public APK
        // always has a real illustrated hero backdrop even when no game disc artwork is installed.
        cinematicPoster(scene);
        // Departure (said so, M6-NOTES): the template's hero is a night scene and its text stands on dark; the 360's loading-screen art is
        // pastel daylight, so a soft dark run under the text keeps it readable (black 62 % at the left edge to 0 at 0.5 W)
        shade(scene, 0, HERO_TOP, MenuLayout.W * 0.5f, HERO_BOTTOM - HERO_TOP, 0.62f, 0f, true);
        int barItems = scene.items.size(), barHits = scene.hits.size();
        // the hero's text: the highlighted item's name, then its state text (a paragraph per line, an empty line between)
        int sel = page.column == null ? -1 : Math.max(0, Math.min(page.columnSelected, page.column.length - 1));
        scene.layer(Scene.CONTENT);
        if (sel >= 0) at(scene, page.column[sel].toUpperCase(Locale.ROOT), TEXT_LEFT, TITLE_BASE, MenuLayout.W / 2f, TITLE_PX, cond, game,
                Scene.LEFT, WHITE);
        List<String> lines = paragraph(page, measure, face);
        for (int i = 0; i < lines.size(); ++i) at(scene, lines.get(i), TEXT_LEFT, PARA_BASE + i * PARA_PITCH, TEXT_W, PARA_PX, face, game, Scene.LEFT, WHITE);
        // Right-side status panel uses the launcher's real live facts (data, game code and controller).
        // No invented achievements, progress percentage or FPS counters.
        float infoX = t(600f), infoY = t(112f), infoW = t(360f), infoH = t(250f);
        scene.round(infoX, infoY, infoW, infoH, t(7f), 0xE60A0D12);
        scene.round(infoX, infoY, t(5f), infoH, t(2f), MenuLayout.GTA_GOLD);
        at(scene, "QUICK STATUS", infoX + t(24f), infoY + t(36f), infoW - t(48f), t(18f), cond, game, Scene.LEFT, MenuLayout.GTA_GOLD);
        scene.rect(infoX + t(24f), infoY + t(52f), infoW - t(48f), t(1.5f), 0x66FFFFFF);
        int facts = Math.min(3, page.rows.size());
        for (int i = 0; i < facts; ++i) {
            MenuScenes.Row fact = page.rows.get(i);
            float yy = infoY + t(91f) + i * t(48f);
            String label = Scene.fit(fact.label == null ? "STATUS" : fact.label.toUpperCase(Locale.ROOT),
                    t(11f), face, t(145f), measure);
            String value = Scene.fit(fact.value == null ? "—" : fact.value.toUpperCase(Locale.ROOT),
                    t(11f), face, infoW - t(198f), measure);
            at(scene, label, infoX + t(24f), yy, t(150f), t(12f), face, game, Scene.LEFT, 0xFFB9BEC7);
            at(scene, value, infoX + t(174f), yy, infoW - t(198f), t(12f), face, game, Scene.LEFT,
                    fact.enabled ? WHITE : 0xFFFFC86A);
            scene.rect(infoX + t(24f), yy + t(15f), infoW - t(48f), t(1f), 0x33FFFFFF);
        }
        at(scene, "SELECT A MODE TO CONTINUE", infoX + t(24f), infoY + t(226f), infoW - t(48f),
                t(10f), face, game, Scene.LEFT, 0xFFB9BEC7);
        // A restrained status rail gives the landing a finished game-hub feel without pretending to measure live FPS.
        scene.rect(t(66f), t(386f), t(894f), t(1.5f), 0x55FFFFFF);
        at(scene, "FIVEPOCKET  /  GAME HUB", t(66f), t(402f), t(420f), t(10f), face, game, Scene.LEFT, 0xFFC7CBD2);
        // the tiles
        scene.layer(Scene.CHROME);
        int count = page.column == null ? 0 : Math.min(page.column.length, MAX_TILES_LOCKED);
        // 1.2.0: the pre-setup column has six tiles (Set Up Game, the three locked modes, Verify, Import): the row is narrowed to fit
        // the same width; five or fewer keep the template's size
        float fit = count > MAX_TILES ? (MenuLayout.W - 2 * TILE_LEFT) / ((count - 1) * TILE_PITCH + TILE_W) : 1f;   // (the last tile ends at the right margin)
        final float TILE_PITCH = LandingScenes.TILE_PITCH * fit, TILE_W = LandingScenes.TILE_W * fit, TILE_H = LandingScenes.TILE_H * fit;
        final float CAPTION_BASE = TILE_TOP + TILE_H - t(11f) + t(0.5f);
        for (int i = 0; i < count; ++i) {
            float tx = TILE_LEFT + i * TILE_PITCH;
            if (i == sel && page.columnLit) scene.round(tx - FRAME, TILE_TOP - FRAME, TILE_W + 2 * FRAME, TILE_H + 2 * FRAME, t(5f), MenuLayout.GTA_GOLD);
            String art = page.columnArt != null ? page.columnArt[i] : null;
            if (art != null && measure.hasPicture(art)) scene.image(art, tx, TILE_TOP, TILE_W, TILE_H);
            else {
                scene.round(tx, TILE_TOP, TILE_W, TILE_H, t(4f), GROUND);
                tileArt(scene, tx, TILE_TOP, TILE_W, TILE_H, page.column[i]);
            }
            shade(scene, tx, TILE_TOP + TILE_H * 0.5f, TILE_W, TILE_H * 0.5f, 0f, 0.6f, false);   // under the caption (same departure)
            boolean enabled = page.columnEnabled == null || page.columnEnabled[i];
            if (!enabled) scene.rect(tx, TILE_TOP, TILE_W, TILE_H, DIMMED);
            if (page.columnLocked != null && i < page.columnLocked.length && page.columnLocked[i]) padlock(scene, tx + TILE_W / 2f, TILE_TOP + TILE_H * 0.42f, TILE_H * 0.36f);
            // (1.2.0: the caption scales with a narrowed row, and a caption still wider than its tile - the fallback face before the disc's
            //  condensed one exists - is set smaller until it fits, never past the tile)
            String caption = page.column[i].toUpperCase(Locale.ROOT);
            float room = TILE_W - 2 * CAPTION_PAD * fit, px = CAPTION_PX * fit, wide = measure.width(caption, px, cond);
            if (wide > room && wide > 0f) px *= room / wide;
            at(scene, caption, tx + CAPTION_PAD * fit, CAPTION_BASE, room, px, cond, game, Scene.LEFT, enabled ? WHITE : 0xFF9A9A9A);
            scene.hit(tx, TILE_TOP, TILE_W, TILE_H, MenuLayout.HIT_COLUMN + i);
        }
        // the hint line and the prompts: the list tabs' chip and icon rule (one prompt style on every tab)
        if (sel >= 0) at(scene, hint(page, sel), TEXT_LEFT - t(1f), HINT_BASE, MenuLayout.W / 2f, PARA_PX, face, game, Scene.LEFT, WHITE);
        EnhancedScenes.prompts(scene, page.prompts, touchIcons, measure, true);
        float down = Math.max(0, panelH - MenuLayout.H) / 2f;
        if (down > 0f) lower(scene, barItems, barHits, down);
        // the shared top tab bar last, at the panel's own top edge (EnhancedScenes.build draws it the same way, after its place())
        scene.layer(Scene.CHROME);
        if (page.tabs.length > 1) EnhancedScenes.tabBar(scene, page, measure);
        scene.panelW = MenuLayout.W;
        scene.panelH = panelH;
        scene.contentKey = "landing/" + page.tab + "/" + sel;
        return scene;
    }

    /** Below the bar everything moves down by `down`, and the hero band (the art and its shade, from HERO_TOP) grows by it. */
    static void lower(Scene scene, int fromItem, int fromHit, float down) {
        for (int i = 0; i < scene.items.size(); ++i) {
            Scene.Item it = scene.items.get(i);
            if (it.type == Scene.FILL || it.type == Scene.BACKDROP) continue;
            if (Math.abs(it.y - HERO_TOP) < 0.5f && Math.abs(it.y + it.h - HERO_BOTTOM) < 0.5f) { it.h += down; continue; }
            if (it.type == Scene.RECT && Math.abs(it.y - HERO_BOTTOM) < 0.5f && Math.abs(it.y + it.h - MenuLayout.H) < 0.5f && it.w >= MenuLayout.W - 0.5f) {
                it.y += down; it.h += down; continue;   // the black under the band reaches the panel's bottom
            }
            if (it.points != null) {   // a POLY / LINE (the icons' glyphs) lives in its points
                if (it.points.length > 1 && it.points[1] >= HERO_TOP - 0.5f) for (int p = 1; p < it.points.length; p += 2) it.points[p] += down;
                continue;
            }
            if (it.y >= HERO_TOP - 0.5f) it.y += down;
        }
        java.util.List<Scene.Hit> hits = new java.util.ArrayList<Scene.Hit>(scene.hits);
        scene.hits.clear();
        for (Scene.Hit h : hits) scene.hit(h.x, h.y >= HERO_TOP - 0.5f ? h.y + down : h.y, h.w, h.h, h.id);
    }

    /** Abstract illustrated mode-card artwork: original vector graphics, never fake screenshots or copied game photos. */
    static void tileArt(Scene s, float x, float y, float w, float h, String label) {
        String name = label == null ? "" : label.toUpperCase(Locale.ROOT);
        int sky = name.contains("ONLINE") ? 0xFF27465B : name.contains("SANDBOX") ? 0xFF4B4730
                : name.contains("IMPORT") ? 0xFF3B4650 : name.contains("VERIFY") ? 0xFF304A43 : 0xFF5A3A32;
        int low = name.contains("ONLINE") ? 0xFF101E2B : name.contains("SANDBOX") ? 0xFF1D2928
                : name.contains("IMPORT") ? 0xFF141B25 : name.contains("VERIFY") ? 0xFF15251F : 0xFF211D24;
        s.gradient(x, y, w, h, sky, low, false);
        float horizon = y + h * 0.70f;
        s.disc(x + w * 0.78f, y + h * 0.25f, h * 0.13f, 0x99FFD27A);
        s.rect(x, horizon, w, h * 0.30f, 0xAA101820);
        for (int i = 0; i < 7; i++) {
            float bx = x + w * (0.04f + i * 0.145f);
            float bh = h * (0.18f + (i % 3) * 0.11f);
            s.rect(bx, horizon - bh, w * 0.095f, bh, 0xAA0C151D);
            s.rect(bx + w * 0.025f, horizon - bh + h * 0.035f, w * 0.012f, bh * 0.68f, 0x88FFD27A);
        }
        if (name.contains("STORY") || name.contains("MODE")) {
            s.poly(0xFF0A1118, x+w*0.18f,y+h*0.76f, x+w*0.31f,y+h*0.57f, x+w*0.61f,y+h*0.57f,
                    x+w*0.79f,y+h*0.76f, x+w*0.83f,y+h*0.88f, x+w*0.14f,y+h*0.88f);
            s.disc(x+w*0.32f,y+h*0.86f,h*0.09f,0xFF080C11);
            s.disc(x+w*0.69f,y+h*0.86f,h*0.09f,0xFF080C11);
        } else if (name.contains("SANDBOX")) {
            s.line(0xFFFFC928,h*0.025f,x+w*0.12f,y+h*0.79f,x+w*0.88f,y+h*0.50f);
            s.line(0x99FFFFFF,h*0.012f,x+w*0.20f,y+h*0.88f,x+w*0.80f,y+h*0.60f);
        } else if (name.contains("ONLINE")) {
            for(int i=0;i<4;i++) s.ring(x+w*(0.28f+i*0.14f),y+h*0.48f,h*(0.08f+i*0.035f),h*0.012f,0xAAFFD27A);
        } else {
            s.round(x+w*0.36f,y+h*0.34f,w*0.28f,h*0.32f,h*0.025f,0xCC0A1118);
            s.line(0xFFFFC928,h*0.025f,x+w*0.42f,y+h*0.50f,x+w*0.48f,y+h*0.57f,x+w*0.59f,y+h*0.42f);
        }
        s.rect(x, y, w, h*0.045f, 0xAAFFC928);
    }

    /** A warm open-world city poster: sunset, skyline, palms, freeway and a dark muscle car. All vector scene primitives. */
    static void cinematicPoster(Scene s) {
        float y = HERO_TOP, h = HERO_BOTTOM - HERO_TOP;
        s.gradient(0, y, MenuLayout.W, h, 0xFFEF874D, 0xFF182B3C, false);
        // sunset glow and distant ocean
        s.disc(t(825f), t(205f), t(88f), 0xFFFFD18A);
        s.rect(0, t(275f), MenuLayout.W, t(130f), 0xFFB96C55);
        s.rect(0, t(335f), MenuLayout.W, t(70f), 0xFF334B57);
        s.line(0x66FFE1A8, t(2f), t(0f), t(337f), t(1024f), t(337f));
        // distant hills
        s.poly(0xFF46505A, t(0f), t(305f), t(115f), t(260f), t(220f), t(295f), t(340f), t(252f),
                t(470f), t(300f), t(610f), t(248f), t(760f), t(300f), t(1024f), t(245f), t(1024f), t(405f), t(0f), t(405f));
        // skyline layers
        s.rect(t(250f), t(245f), t(774f), t(160f), 0xFF273744);
        float[] bx={300,342,390,435,482,525,572,620,672,718,765,812,860,910,958};
        float[] bw={30,38,27,45,32,42,35,50,30,44,36,48,30,40,36};
        float[] bh={72,104,82,126,91,146,100,174,94,138,112,158,86,122,96};
        for(int i=0;i<bx.length;i++){
            float xx=t(bx[i]), top=t(405f)-t(bh[i]);
            s.rect(xx,top,t(bw[i]),t(bh[i]),(i%3==0)?0xFF354653:0xFF293B49);
            s.rect(xx+t(4f),top+t(8f),t(2f),Math.max(t(8f),t(bh[i])-t(14f)),0x66FFD18A);
            for(int r=0;r<3;r++) for(int q=0;q<2;q++)
                s.rect(xx+t(8f+q*11f),top+t(13f+r*17f),t(3f),t(5f),0xAAFFC77D);
        }
        // pier, road and freeway ribbons
        s.rect(0,t(392f),MenuLayout.W,t(13f),0xFF182B36);
        s.line(0xFFB9A17A,t(5f),t(0f),t(390f),t(1024f),t(390f));
        s.poly(0xFF111C26,t(0f),t(405f),t(1024f),t(405f),t(1024f),t(430f),t(0f),t(430f));
        s.line(0xFFDAA45F,t(3f),t(0f),t(420f),t(1024f),t(420f));
        // palms at the far left and right edges
        s.line(0xFF342B27,t(9f),t(92f),t(405f),t(111f),t(245f));
        s.line(0xFF342B27,t(7f),t(111f),t(245f),t(145f),t(178f));
        for(int i=0;i<6;i++){
            double a=Math.PI*0.18+i*Math.PI*0.22;
            s.line(0xFF24352F,t(7f),t(111f),t(248f),t(111f+(float)Math.cos(a)*82f),t(248f-(float)Math.sin(a)*48f));
        }
        s.line(0xFF342B27,t(7f),t(970f),t(405f),t(958f),t(286f));
        for(int i=0;i<5;i++){
            double a=Math.PI*0.2+i*Math.PI*0.24;
            s.line(0xFF24352F,t(6f),t(958f),t(288f),t(958f+(float)Math.cos(a)*55f),t(288f-(float)Math.sin(a)*34f));
        }
        // muscle car silhouette in the lower-right of the hero, below the information card
        s.poly(0xFF101820,t(585f),t(368f),t(635f),t(345f),t(704f),t(337f),t(750f),t(306f),
                t(854f),t(306f),t(905f),t(338f),t(972f),t(351f),t(1005f),t(375f),
                t(994f),t(399f),t(590f),t(399f));
        s.poly(0xFF243744,t(718f),t(340f),t(759f),t(314f),t(844f),t(314f),t(885f),t(341f));
        s.line(0xFFFFD08A,t(3f),t(760f),t(315f),t(843f),t(315f));
        s.round(t(928f),t(360f),t(48f),t(9f),t(4f),0xFFFF4D42);
        s.round(t(603f),t(361f),t(28f),t(8f),t(3f),0xFFFFB35F);
        s.disc(t(680f),t(397f),t(23f),0xFF080C11);
        s.disc(t(680f),t(397f),t(11f),0xFF89939B);
        s.disc(t(915f),t(397f),t(23f),0xFF080C11);
        s.disc(t(915f),t(397f),t(11f),0xFF89939B);
        // warm road reflections and atmospheric foreground
        s.line(0x66FFB56C,t(4f),t(660f),t(414f),t(980f),t(414f));
        s.line(0x55FFFFFF,t(2f),t(80f),t(428f),t(540f),t(428f));
    }

    /**
     * 1.2.0 (owner: a simple padlock over what is locked): our own vector drawing, white - the shackle an arch of lines, the body a box,
     * a dark keyhole - centred at (cx, cy), size = its height. Nothing from the disc, no picture file.
     */
    static void padlock(Scene scene, float cx, float cy, float size) {
        float bodyW = size * 0.72f, bodyH = size * 0.52f, bodyTop = cy + size / 2f - bodyH, r = bodyW * 0.30f, stroke = size * 0.11f;
        float arcCy = bodyTop, steps = 12;
        float[] arc = new float[2 * ((int) steps + 1) + 4];
        int n = 0;
        arc[n++] = cx - r; arc[n++] = bodyTop + stroke * 0.5f;
        for (int k = 0; k <= steps; ++k) {
            double a = Math.PI + Math.PI * k / steps;
            arc[n++] = cx + (float) (Math.cos(a) * r);
            arc[n++] = arcCy - size * 0.18f + (float) (Math.sin(a) * r);
        }
        arc[n++] = cx + r; arc[n++] = bodyTop + stroke * 0.5f;
        scene.line(WHITE, stroke, arc);
        scene.rect(cx - bodyW / 2f, bodyTop, bodyW, bodyH, WHITE);
        float hole = size * 0.09f;
        scene.rect(cx - hole / 2f, bodyTop + bodyH * 0.30f, hole, bodyH * 0.42f, 0xFF2B2F2C);
    }

    /** A black run from alpha a0 to a1 across the box (horizontal: left to right; else top to bottom). */
    static void shade(Scene scene, float x, float y, float w, float h, float a0, float a1, boolean horizontal) {
        scene.gradient(x, y, w, h, Math.round(a0 * 255f) << 24, Math.round(a1 * 255f) << 24, horizontal);
    }

    /** The paragraph: each info line wrapped to the template's column, an empty line between them; at most PARA_LINES lines. */
    static List<String> paragraph(MenuScenes.Page page, Scene.Measure measure, int face) {
        List<String> out = new ArrayList<String>();
        for (MenuScenes.Line part : page.info) {
            if (part.text == null || part.text.isEmpty()) continue;
            if (!out.isEmpty()) out.add("");
            out.addAll(Scene.wrap(part.text, PARA_PX, face, TEXT_W, measure));
        }
        if (out.size() > PARA_LINES) {
            List<String> cut = new ArrayList<String>(out.subList(0, PARA_LINES));
            cut.set(PARA_LINES - 1, Scene.fit(cut.get(PARA_LINES - 1) + " " + Scene.ELLIPSIS + Scene.ELLIPSIS, PARA_PX, face, TEXT_W, measure));
            return cut;
        }
        return out;
    }

    /** On the tab bar (2026-11-08: the menu opens there): "Select to choose a mode". On a tile: "Select to start Story Mode", or why the
     *  highlighted item cannot be started (its last warning line). */
    static final String BAR_HINT = "Select to choose a mode";
    static String hint(MenuScenes.Page page, int sel) {
        if (!page.columnLit) return BAR_HINT;
        boolean enabled = page.columnEnabled == null || page.columnEnabled[sel];
        if (enabled) return "Select to start " + page.column[sel];
        for (int i = page.info.size() - 1; i >= 0; --i) if (page.info.get(i).tone == MenuScenes.TONE_WARNING) return page.info.get(i).text;
        return page.column[sel] + " cannot be started yet";
    }

    /**
     * A text whose baseline is at `base`: the painter centres a text on its face's ascent and descent, so the box is placed for it
     * (Chalet London 245 / 64, Comprimé 223 / 50 of 256; Nunito Sans 1.011 / 0.353 of the size without the disc's faces).
     */
    static void at(Scene scene, String text, float x, float base, float w, float size, int face, boolean game, int align, int color) {
        float half = face == Scene.GAME_COND && game ? (223f - 50f) / 512f : game ? (245f - 64f) / 512f : (1.011f - 0.353f) / 2f;
        float h = size * 1.3f;
        scene.textExact(text, x, base - half * size - h / 2f, w, h, size, face, align, color);
    }
}
