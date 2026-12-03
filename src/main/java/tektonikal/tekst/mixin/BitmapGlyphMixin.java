package tektonikal.tekst.mixin;

import com.mojang.blaze3d.platform.NativeImage;
//? if >=26.2
import net.minecraft.client.gui.font.providers.BitmapProvider;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import tektonikal.tekst.GlyphBaker;

@Mixin(targets = "net.minecraft.client.gui.font.providers.BitmapProvider$Glyph")
public abstract class BitmapGlyphMixin implements GlyphBaker.PixelSource {
	@Shadow
	@Final
	private float scale;
	@Shadow
	@Final
	private /*? if >=26.2 {*/ BitmapProvider.ImageDataHolder imageData/*?} else {*//*NativeImage image*//*?}*/;
	@Shadow
	@Final
	private int offsetX;
	@Shadow
	@Final
	private int offsetY;
	@Shadow
	@Final
	private int width;
	@Shadow
	@Final
	private int height;

	@Override
	public GlyphBaker.@Nullable Pixels tekst$pixels() {
		NativeImage image = this./*? if >=26.2 {*/imageData.image/*?} else {*//*image*//*?}*/;
		return image.format() != NativeImage.Format.RGBA || this.scale != 1.0F ? null
				: new GlyphBaker.ImagePixels(image, this.offsetX, this.offsetY, this.width, this.height);
	}
}
