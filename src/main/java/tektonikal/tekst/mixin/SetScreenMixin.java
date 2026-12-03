package tektonikal.tekst.mixin;

//? if >= 26.2
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tektonikal.tekst.Tekst;
import tektonikal.tekst.TextCache;

@Mixin(/*? if >= 26.2 {*/Gui.class/*?} else {*//*net.minecraft.client.Minecraft.class*//*?}*/)
public abstract class SetScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"))
    private void tekst$newEpoch(CallbackInfo ci) {
        Tekst.epoch++;
        TextCache.clear();
    }
}
