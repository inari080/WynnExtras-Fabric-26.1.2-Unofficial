package julianh06.wynnextras.mixin;

import julianh06.wynnextras.config.WynnExtrasConfig;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//hides the sidebar scoreboard when "Hide Scoreboard" is on (handy for proffing)
//only the drawing gets cancelled, the scoreboard data still comes in so stuff that reads it
//(like the attack timer) keeps working
@Mixin(Gui.class)
public class InGameHudScoreboardMixin {
    @Inject(
            method = "extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void wynnextras$hideScoreboard(net.minecraft.client.gui.GuiGraphicsExtractor context,
                                           net.minecraft.client.DeltaTracker tickCounter,
                                           CallbackInfo ci) {
        if (WynnExtrasConfig.INSTANCE.hideScoreboard) ci.cancel();
    }
}
