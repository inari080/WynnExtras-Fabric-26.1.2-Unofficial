package julianh06.wynnextras.mixin;

import julianh06.wynnextras.utils.EntityShader;
import julianh06.wynnextras.utils.ShaderVertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.List;

@Mixin(SubmitNodeCollection.class)
public class BatchingRenderCommandQueueMixin {
    @ModifyArgs(
        method = "submitItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeStorage$ItemSubmit;<init>(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"
        )
    )
    private void we$tintItem(Args args) {
        Integer shader = EntityShader.activeShader;
        if (shader == null) return;
        List<BakedQuad> quads = args.get(6);
        if (quads == null || quads.isEmpty()) return;
        int[] tintLayers = args.get(5);
        args.set(5, EntityShader.mixedTintLayers(tintLayers, quads, shader));
        args.set(6, EntityShader.quadsWithDefaultTintIndex(quads));
    }

    @ModifyArg(
        method = "submitModel",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeStorage$ModelSubmit;<init>(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/model/Model;Ljava/lang/Object;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
        ),
        index = 5
    )
    private int we$tintModel(int color) {
        Integer s = EntityShader.activeShader;
        return s != null ? ARGB.multiply(color, s) : color;
    }

    @ModifyArg(
        method = "submitModelPart",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeStorage$ModelPartSubmit;<init>(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/model/geom/ModelPart;IILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ZZILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;I)V"
        ),
        index = 7
    )
    private int we$tintModelPart(int color) {
        Integer s = EntityShader.activeShader;
        return s != null ? ARGB.multiply(color, s) : color;
    }

    @ModifyArg(
        method = "submitCustomGeometry",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/CustomFeatureRenderer$Storage;add(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;)V"
        ),
        index = 2
    )
    private SubmitNodeCollector.CustomGeometryRenderer we$tintCustom(SubmitNodeCollector.CustomGeometryRenderer original) {
        Integer shader = EntityShader.activeShader;
        if (shader == null) return original;
        return (entry, consumer) -> original.render(entry, ShaderVertexConsumer.wrap(consumer, shader));
    }
}
