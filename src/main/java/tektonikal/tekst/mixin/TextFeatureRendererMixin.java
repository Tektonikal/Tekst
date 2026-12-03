package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.TextData;

@Mixin(TextFeatureRenderer.class)
public abstract class TextFeatureRendererMixin {
	//? if >=26.2 {
	@WrapOperation(method = /*? if >=26.3 {*/"renderText"/*?} else {*//*"buildGroup"*//*?}*/, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/gui/Font$PreparedText;visit(Lnet/minecraft/client/gui/Font$GlyphVisitor;)V"))
	private /*? if >=26.3 {*/ static /*?}*/void tekst$stringQuads(Font.PreparedText prepared, Font.GlyphVisitor visitor, Operation<Void> original) {
		TextData.visitWorld(prepared, visitor, original);
	}
	//?}
}
