package tektonikal.tekst.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tektonikal.tekst.Tekst;
import tektonikal.tekst.TextData;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow
    @Final
    private GuiRenderState renderState;

    @Inject(method = "render", at = @At("HEAD"))
    private void tekst$nextFrame(CallbackInfo ci) {
        Tekst.nextFrame();
    }

    @WrapMethod(method = "prepareText")
    private void tekst$submitRuns(Operation<Void> original) {
        if (Tekst.enabled) {
            this.renderState.forEachText(text -> TextData.submit(this.renderState, text));
        } else {
            original.call();
        }
    }
}
