package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import tektonikal.tekst.TextData;

@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.feature.NameTagFeatureRenderer")
public abstract class NameTagFeatureRendererMixin {
	//? if =26.2 {
	/*@WrapOperation(method = "buildGroup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font$PreparedText;visit(Lnet/minecraft/client/gui/Font$GlyphVisitor;)V"))
	private void tekst$stringQuads(Font.PreparedText prepared, Font.GlyphVisitor visitor, Operation<Void> original) {
		TextData.visitWorld(prepared, visitor, original);
	}
	*///?}
}
