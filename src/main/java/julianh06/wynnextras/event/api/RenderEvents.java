package julianh06.wynnextras.event.api;

import com.mojang.blaze3d.vertex.PoseStack;
import julianh06.wynnextras.annotations.WEModule;
import julianh06.wynnextras.event.RenderWorldEvent;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;

@WEModule
public class RenderEvents {
    public RenderEvents() {
        LevelRenderEvents.END_MAIN.register(event -> {
            MultiBufferSource vertexConsumers = event.bufferSource();
            if (!(vertexConsumers instanceof MultiBufferSource.BufferSource immediateVertexConsumers)) return;

            PoseStack stack = event.poseStack();

            new RenderWorldEvent(stack, event.gameRenderer().getMainCamera(), immediateVertexConsumers, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), event.submitNodeCollector()).post();
        });
    }
}
