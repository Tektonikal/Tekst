package tektonikal.tekst.mixin;

import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import tektonikal.tekst.GlyphBaker;

@Mixin(BakedSheetGlyph.class)
public abstract class BakedSheetGlyphMixin implements GlyphBaker.Baked {
    @Shadow
    @Final
    private float left;
    @Shadow
    @Final
    private float up;

    @Unique
    private GlyphBaker.PixelSource tekst$source;
    @Unique
    private GlyphBaker.Pixels tekst$pixels;
    @Unique
    private UnbakedGlyph.Stitcher tekst$stitcher;
    @Unique
    private BakedGlyph[] tekst$variants;

    @Override
    public void tekst$source(GlyphBaker.@Nullable PixelSource source, GlyphBaker.@Nullable Pixels pixels, UnbakedGlyph.Stitcher stitcher, boolean original) {
        this.tekst$source = source;
        this.tekst$pixels = pixels;
        this.tekst$stitcher = stitcher;
        this.tekst$variants = original ? new BakedGlyph[GlyphBaker.VARIANT_COUNT] : null;
    }

    @Override
    public GlyphBaker.@Nullable Pixels tekst$pixels() {
        if (this.tekst$source != null) {
            this.tekst$pixels = this.tekst$source.tekst$pixels();
            this.tekst$source = null;
        }
        return this.tekst$pixels;
    }

    @Override
    public UnbakedGlyph.Stitcher tekst$stitcher() {
        return this.tekst$stitcher;
    }

    @Override
    public float tekst$left() {
        return this.left;
    }

    @Override
    public float tekst$up() {
        return this.up;
    }

    @Override
    public BakedGlyph @Nullable [] tekst$variants() {
        return this.tekst$variants;
    }
}
