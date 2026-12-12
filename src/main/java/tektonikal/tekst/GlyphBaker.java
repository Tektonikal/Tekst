package tektonikal.tekst;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
//? if >= 26.3 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class GlyphBaker {
    public static final int SHADOW_VARIANT = 0;
    public static final int BOLD_VARIANT = 1;
    public static final int BOLD_SHADOW_VARIANT = 2;
    public static final int VARIANT_COUNT = 3;
    private static final int MAX_GLYPH_SIZE = 254;

    public interface Pixels {
        int width();

        int height();

        int argb(int x, int y);

        default boolean hasBinaryAlpha() {
            for (int y = 0; y < this.height(); y++) {
                for (int x = 0; x < this.width(); x++) {
                    int alpha = ARGB.alpha(this.argb(x, y));
                    if (alpha != 0 && alpha != 255) {
                        return false;
                    }
                }
            }
            return true;
        }

        default boolean ensureFullyWhite() {
            for (int y = 0; y < this.height(); y++) {
                for (int x = 0; x < this.width(); x++) {
                    int pixel = this.argb(x, y);
                    if (ARGB.alpha(pixel) != 0 && (pixel & 0xFFFFFF) != 0xFFFFFF) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    public static final class ImagePixels implements Pixels {
        private final int width, height;
        private final int[] data;
        private final boolean binaryAlpha, white;

        public ImagePixels(NativeImage image, int offsetX, int offsetY, int width, int height) {
            this.width = width;
            this.height = height;
            this.data = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    this.data[y * width + x] = image.getPixel(offsetX + x, offsetY + y);
                }
            }
            this.binaryAlpha = Pixels.super.hasBinaryAlpha();
            this.white = Pixels.super.ensureFullyWhite();
        }

        @Override
        public int width() {
            return this.width;
        }

        @Override
        public int height() {
            return this.height;
        }

        @Override
        public int argb(int x, int y) {
            return this.data[y * this.width + x];
        }

        @Override
        public boolean hasBinaryAlpha() {
            return this.binaryAlpha;
        }

        @Override
        public boolean ensureFullyWhite() {
            return this.white;
        }
    }

    public interface PixelSource {
        @Nullable Pixels tekst$pixels();
    }

    public interface Baked {
        void tekst$source(@Nullable PixelSource source, @Nullable Pixels pixels, UnbakedGlyph.Stitcher stitcher, boolean original);

        @Nullable Pixels tekst$pixels();

        BakedGlyph @Nullable [] tekst$variants();

        UnbakedGlyph.Stitcher tekst$stitcher();

        float tekst$left();

        float tekst$up();
    }

    private record Image(int width, int height, int[] data) implements Pixels {
        @Override
        public int argb(int x, int y) {
            return this.data[y * this.width + x];
        }

        @Override
        public boolean hasBinaryAlpha() {
            return true;
        }

        void paintGlyph(Pixels source, int x, int y, int boldOffset, int shadowOffset, int color, int shadowColor, boolean quarterShadow) {
            if (shadowColor != 0) {
                this.blit(source, x + shadowOffset, y + shadowOffset, shadowColor, quarterShadow);
                if (boldOffset != 0) {
                    this.blit(source, x + shadowOffset + boldOffset, y + shadowOffset, shadowColor, quarterShadow);
                }
            }
            this.blit(source, x, y, color, false);
            if (boldOffset != 0) {
                this.blit(source, x + boldOffset, y, color, false);
            }
        }

        GlyphBitmap bitmap(float left, float top) {
            return new GlyphBitmap() {
                @Override
                public int getPixelWidth() {
                    return width;
                }

                @Override
                public int getPixelHeight() {
                    return height;
                }

                @Override
                public float getOversample() {
                    return 1.0F;
                }

                @Override
                public float getLeft() {
                    return left;
                }

                @Override
                public float getTop() {
                    return top;
                }

                @Override
                public boolean isColored() {
                    return true;
                }

                @Override
                public void upload(int x, int y, GpuTexture texture) {
                    try (NativeImage out = new NativeImage(width, height, false)) {
                        long pointer = out.getPointer();
                        for (int i = 0; i < data.length; i++) {
                            MemoryUtil.memPutInt(pointer + 4L * i, ARGB.toABGR(data[i]));
                        }
                        //? if >= 26.3 {
                        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
                        GpuBufferSlice staging = encoder.transientMemory().uploadStaging(out.getPixelBytes(), 4L, 16);
                        encoder.copyBufferToTexture(staging, 0, 0, width, height, texture, x, y, width, height, 0, 0);
                        //?} else if >= 26.2 {
                        /*RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, out, 0, 0, x, y);
                        *///?} else
                        /*RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, out, 0, 0, x, y, width, height, 0, 0);*/
                    }
                }
            };
        }

        boolean overlaps(Pixels source, int dx, int dy) {
            for (int y = 0; y < source.height(); y++) {
                for (int x = 0; x < source.width(); x++) {
                    if (ARGB.alpha(source.argb(x, y)) != 0 && ARGB.alpha(this.data[(y + dy) * this.width + x + dx]) != 0) {
                        return true;
                    }
                }
            }
            return false;
        }

        void blit(Pixels source, int dx, int dy, int tint, boolean quarter) {
            for (int y = 0; y < source.height(); y++) {
                for (int x = 0; x < source.width(); x++) {
                    int pixel = source.argb(x, y);
                    if (ARGB.alpha(pixel) != 0) {
                        pixel = quarter ? ARGB.scaleRGB(pixel, 0.25F) : pixel;
                        int index = (y + dy) * this.width + x + dx;
                        this.data[index] = tint == -1 ? pixel : multiply(pixel, tint);
                    }
                }
            }
        }
    }

    private static int multiply(int texel, int color) {
        return ARGB.color(times(ARGB.alpha(texel), ARGB.alpha(color)), times(ARGB.red(texel), ARGB.red(color)),
                times(ARGB.green(texel), ARGB.green(color)), times(ARGB.blue(texel), ARGB.blue(color)));
    }

    private static int times(int channel, int other) {
        return (channel * other + 127) / 255;
    }

    public static TextRenderable.@Nullable Styled create(BakedGlyph glyph, float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset,
                                                         Operation<TextRenderable.Styled> original) {
        BakedGlyph[] variants = Tekst.enabled && glyph instanceof Baked baked ? baked.tekst$variants() : null;
        if (variants != null && shadowColor != 0 && !style.isBold() && !style.isItalic() && ARGB.alpha(color) == 255
                && !style.isStrikethrough() && !style.isUnderlined() && variants[SHADOW_VARIANT] != glyph
                && (variants[SHADOW_VARIANT] != null || RenderSystem.isOnRenderThread())
                && exactShadow(((Baked) glyph).tekst$pixels(), color, shadowColor)) {
            BakedGlyph shadowed = variant(glyph, variants, SHADOW_VARIANT);
            if (shadowed != null) {
                return original.call(shadowed, x, y, color, 0, style, boldOffset, shadowOffset);
            }
        }
        return original.call(glyph, x, y, color, shadowColor, style, boldOffset, shadowOffset);
    }

    public static @Nullable TextRenderable bold(BakedSheetGlyph.GlyphInstance glyph) {
        BakedGlyph[] variants = glyph.glyph() instanceof Baked baked ? baked.tekst$variants() : null;
        GlyphInfo info = glyph.glyph().info();
        boolean shadow = glyph.shadowColor() != 0;
        int slot = shadow ? BOLD_SHADOW_VARIANT : BOLD_VARIANT;
        float x = left(glyph), y = top(glyph);
        if (variants == null || variants[slot] == glyph.glyph() || glyph.style().isItalic() || ARGB.alpha(glyph.color()) != 255 || x != (int) x || y != (int) y
                || glyph.boldOffset() != info.getBoldOffset() || (shadow && (glyph.shadowOffset() != info.getShadowOffset()
                || !exactShadow(((Baked) glyph.glyph()).tekst$pixels(), glyph.color(), glyph.shadowColor())))) {
            return null;
        }
        BakedGlyph bold = variant(glyph.glyph(), variants, slot);
        return bold == null ? null : bold.createGlyph(glyph.x(), glyph.y(), glyph.color(), 0, glyph.style().withBold(false), 0, 0);
    }

    private static @Nullable BakedGlyph variant(BakedGlyph glyph, BakedGlyph[] variants, int slot) {
        if (variants[slot] == null) {
            BakedGlyph made = bake((Baked) glyph, glyph.info(), slot != SHADOW_VARIANT, slot != BOLD_VARIANT);
            variants[slot] = made == null ? glyph : made;
        }
        return variants[slot] == glyph ? null : variants[slot];
    }

    private static boolean exactShadow(@Nullable Pixels pixels, int color, int shadowColor) {
        if (pixels == null || !Tekst.bakeTextColors || shadowColor != ARGB.scaleRGB(color, 0.25F)) {
            return false;
        }
        if (pixels.ensureFullyWhite()) {
            return exactTexel(-1, color);
        }
        for (int y = 0; y < pixels.height(); y++) {
            for (int x = 0; x < pixels.width(); x++) {
                int texel = pixels.argb(x, y);
                if (ARGB.alpha(texel) != 0 && !exactTexel(texel, color)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean exactTexel(int texel, int color) {
        for (int shift = 0; shift < 24; shift += 8) {
            int t = texel >> shift & 0xFF, c = color >> shift & 0xFF;
            if (times(t / 4, c) != times(t, c / 4)) {
                return false;
            }
        }
        return true;
    }

    private static @Nullable BakedGlyph bake(Baked base, GlyphInfo info, boolean bold, boolean shadow) {
        Pixels pixels = base.tekst$pixels();
        if (pixels == null || !pixels.hasBinaryAlpha()) {
            return null;
        }
        float shadowOffset = shadow ? info.getShadowOffset() : 0, boldOffset = bold ? info.getBoldOffset() : 0;
        int so = (int) shadowOffset, bo = (int) boldOffset, width = pixels.width() + so + bo, height = pixels.height() + so;
        if (shadowOffset != so || boldOffset != bo || so < 0 || bo < 0 || (bold && bo == 0) || width > MAX_GLYPH_SIZE || height > MAX_GLYPH_SIZE) {
            return null;
        }
        Image image = new Image(width, height, new int[width * height]);
        image.paintGlyph(pixels, 0, 0, bo, so, -1, shadow ? -1 : 0, true);
        UnbakedGlyph.Stitcher stitcher = base.tekst$stitcher();
        BakedGlyph baked = stitcher.stitch(info, image.bitmap(base.tekst$left(), base.tekst$up()));
        if (!(baked instanceof Baked result) || baked == stitcher.getMissing()) {
            return null;
        }
        result.tekst$source(null, Tekst.stringQuads ? image : null, stitcher, false);
        return baked;
    }

    public static final class QuadPage {
        private final int slot;
        private final Identifier id;
        private final FontTexture texture;
        private final long created = Tekst.frameNanos;
        long used = Tekst.frameNanos;
        boolean evicted;

        private QuadPage(int slot) {
            this.slot = slot;
            this.id = Identifier.fromNamespaceAndPath("tekst", "string_quads/" + slot);
            //? if >= 26.4 {
            /*this.texture = new FontTexture(Minecraft.getInstance().getTextureManager(), this.id, GlyphRenderTypes.createForColorTexture(this.id), true);
            *///?} else {
            this.texture = new FontTexture(this.id::toString, GlyphRenderTypes.createForColorTexture(this.id), true);
            Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
            //?}
        }

        private void evict() {
            this.evicted = true;
            evictions++;
            //? if >= 26.4 {
            /*this.texture.close();
            *///?} else
            Minecraft.getInstance().getTextureManager().release(this.id);
        }
    }

    private static final int QUAD_TEXELS = 1 << 20;
    private static final QuadPage[] quadPages = new QuadPage[16];
    static int evictions;
    private static int pageLimit = quadPages.length;
    private static final GlyphInfo QUAD_INFO = GlyphInfo.simple(0);
    private static final Style ITALIC = Style.EMPTY.withItalic(true);
    private static @Nullable QuadPage doomed;
    private static long lastDoomed;

    static void tick() {
        if (doomed != null && quadPages[doomed.slot] == doomed) {
            doomed.evict();
            quadPages[doomed.slot] = null;
        }
        doomed = null;
    }

    public static void clearQuadPages() {
        doomed = null;
        for (int slot = 0; slot < quadPages.length; slot++) {
            if (quadPages[slot] != null) {
                quadPages[slot].evict();
                quadPages[slot] = null;
            }
        }
    }

    public static TextData.Run[] stringQuads(TextData.Run[] runs, boolean world, List<QuadPage> pages) {
        TextData.RunBuilder result = new TextData.RunBuilder();
        for (TextData.Run run : runs) {
            if (!world && !oneStretch(run)) {
                result.addRun(run);
                continue;
            }
            List<TextRenderable> out = new ArrayList<>(run.glyphs().size());
            List<BakedSheetGlyph.GlyphInstance> stretch = new ArrayList<>();
            for (TextRenderable renderable : run.glyphs()) {
                BakedSheetGlyph.GlyphInstance glyph = renderable instanceof BakedSheetGlyph.GlyphInstance instance && fits(instance, world) ? instance : null;
                if (glyph == null || (!stretch.isEmpty() && !sameGrid(stretch.getFirst(), glyph))) {
                    flush(stretch, out, pages);
                }
                if (glyph != null) {
                    stretch.add(glyph);
                } else {
                    out.add(renderable);
                }
            }
            flush(stretch, out, pages);
            for (TextRenderable renderable : out) {
                result.add(renderable);
            }
            result.endRun();
        }
        return result.build();
    }

    private static boolean fits(BakedSheetGlyph.GlyphInstance glyph, boolean world) {
        Pixels pixels = ((Baked) glyph.glyph()).tekst$pixels();
        float shadow = shadow(glyph), bold = boldOffset(glyph);
        return pixels != null && (!glyph.style().isItalic() || shadow == 0) && (!glyph.style().isBold() || (world && bold >= 1))
                && (!world || glyph.shadowColor() == 0 || (!glyph.style().isStrikethrough() && !glyph.style().isUnderlined()))
                && (ARGB.alpha(glyph.color()) == 255 || (shadow == 0 && bold == 0)) && (glyph.shadowColor() == 0 || ARGB.alpha(glyph.shadowColor()) == 255)
                && shadow == (int) shadow && bold == (int) bold && pixels.hasBinaryAlpha();
    }

    private static boolean oneStretch(TextData.Run run) {
        if (!(run.glyphs().getFirst() instanceof BakedSheetGlyph.GlyphInstance first)) {
            return false;
        }
        for (TextRenderable renderable : run.glyphs()) {
            if (!(renderable instanceof BakedSheetGlyph.GlyphInstance glyph) || !fits(glyph, false) || !sameGrid(first, glyph)) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameGrid(BakedSheetGlyph.GlyphInstance first, BakedSheetGlyph.GlyphInstance glyph) {
        float fx = frac(left(first)), fy = frac(top(first));
        float x = left(glyph) - fx, y = top(glyph) - fy;
        boolean italic = first.style().isItalic();
        return ARGB.alpha(glyph.color()) == ARGB.alpha(first.color()) && x == (int) x && y == (int) y
                && glyph.style().isItalic() == italic && (!italic || glyph.y() == first.y());
    }

    private static void flush(List<BakedSheetGlyph.GlyphInstance> stretch, List<TextRenderable> out, List<QuadPage> pages) {
        TextRenderable.Styled quad = stretch.size() >= 2 ? stringQuad(stretch, pages) : null;
        if (quad != null) {
            out.add(quad);
        } else {
            out.addAll(stretch);
        }
        stretch.clear();
    }

    private static TextRenderable.@Nullable Styled stringQuad(List<BakedSheetGlyph.GlyphInstance> glyphs, List<QuadPage> pages) {
        BakedSheetGlyph.GlyphInstance first = glyphs.getFirst();
        float fx = frac(left(first)), fy = frac(top(first));
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, alpha = ARGB.alpha(first.color());
        for (BakedSheetGlyph.GlyphInstance glyph : glyphs) {
            Pixels pixels = ((Baked) glyph.glyph()).tekst$pixels();
            int x = (int) (left(glyph) - fx), y = (int) (top(glyph) - fy), shadow = (int) shadow(glyph), bold = (int) boldOffset(glyph);
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x + pixels.width() + shadow + bold);
            maxY = Math.max(maxY, y + pixels.height() + shadow);
        }
        int width = maxX - minX, height = maxY - minY;
        if (width > MAX_GLYPH_SIZE || height > MAX_GLYPH_SIZE) {
            return null;
        }
        Image image = new Image(width, height, new int[width * height]);
        for (BakedSheetGlyph.GlyphInstance glyph : glyphs) {
            Pixels pixels = ((Baked) glyph.glyph()).tekst$pixels();
            int x = (int) (left(glyph) - fx) - minX, y = (int) (top(glyph) - fy) - minY, shadow = (int) shadow(glyph);
            if (alpha != 255 && image.overlaps(pixels, x, y)) {
                return null;
            }
            int bold = (int) boldOffset(glyph), color = glyph.color() | 0xFF000000;
            image.paintGlyph(pixels, x, y, bold, shadow, color, shadow != 0 ? glyph.shadowColor() : 0, false);
        }
        float baseline = first.style().isItalic() ? first.y() : 0;
        BakedGlyph baked = stitchQuad(image.bitmap(minX + fx, minY + fy - baseline), pages);
        return baked == null ? null : baked.createGlyph(0, baseline, alpha << 24 | 0xFFFFFF, 0, first.style().isItalic() ? ITALIC : Style.EMPTY, 0, 0);
    }

    private static int lastSlot;

    private static @Nullable BakedGlyph stitchQuad(GlyphBitmap bitmap, List<QuadPage> pages) {
        QuadPage target = null;
        BakedGlyph glyph = null;
        int free = -1, oldest = -1;
        for (int i = 0; i < quadPages.length; i++) {
            int slot = (lastSlot + i) % quadPages.length;
            QuadPage page = quadPages[slot];
            if (page == null) {
                if (slot < pageLimit) {
                    free = slot;
                    break;
                }
            } else if ((glyph = page.texture.add(QUAD_INFO, bitmap)) != null) {
                target = page;
                lastSlot = slot;
                break;
            } else if (oldest < 0 || page.used < quadPages[oldest].used) {
                oldest = slot;
            }
        }
        if (target == null) {
            if (free < 0) {
                if (Tekst.frameNanos - quadPages[oldest].used < 1_000_000_000L) {
                    if (doomed == null && Tekst.frameNanos - lastDoomed > 10_000_000_000L) {
                        doomed = Arrays.stream(quadPages).filter(Objects::nonNull).min(Comparator.comparingLong(page -> page.created)).orElseThrow();
                        lastDoomed = Tekst.frameNanos;
                    }
                    return null;
                }
                quadPages[oldest].evict();
                free = oldest;
            }
            target = quadPages[free] = new QuadPage(free);
            lastSlot = free;
            //? if >= 26.4 {
            /*long texels = 256L * 256;
            *///?} else {
            GpuTexture texture = target.texture.getTexture();
            long texels = (long) texture.getWidth(0) * texture.getHeight(0);
            //?}
            pageLimit = Math.clamp(QUAD_TEXELS / texels, 1, quadPages.length);
            glyph = target.texture.add(QUAD_INFO, bitmap);
        }
        target.used = Tekst.frameNanos;
        if (!pages.contains(target)) {
            pages.add(target);
        }
        return glyph;
    }

    private static float left(BakedSheetGlyph.GlyphInstance glyph) {
        return glyph.x() + ((Baked) glyph.glyph()).tekst$left();
    }

    private static float top(BakedSheetGlyph.GlyphInstance glyph) {
        return glyph.y() + ((Baked) glyph.glyph()).tekst$up();
    }

    private static float frac(float value) {
        return value - (float) Math.floor(value);
    }

    private static float shadow(BakedSheetGlyph.GlyphInstance glyph) {
        return glyph.shadowColor() != 0 ? glyph.shadowOffset() : 0;
    }

    private static float boldOffset(BakedSheetGlyph.GlyphInstance glyph) {
        return glyph.style().isBold() ? glyph.boldOffset() : 0;
    }
}
