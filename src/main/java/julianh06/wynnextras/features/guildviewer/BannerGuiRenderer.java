package julianh06.wynnextras.features.guildviewer;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import org.joml.Quaternionf;

public class BannerGuiRenderer extends PictureInPictureRenderer<BannerGuiElementState> {
    private final SpriteGetter sprite;

    public BannerGuiRenderer(MultiBufferSource.BufferSource immediate, SpriteGetter sprite) {
        super(immediate);
        this.sprite = sprite;
    }

    @Override
    protected void renderToTexture(BannerGuiElementState state, PoseStack matrixStack) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        matrixStack.translate(0.0F, 0.0F, 0.0F);
        matrixStack.mulPose(new Quaternionf().rotateY(-0.5f));
        FeatureRenderDispatcher renderDispatcher = Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher();
        SubmitNodeStorage orderedRenderCommandQueueImpl = renderDispatcher.getSubmitNodeStorage();

        Minecraft client = Minecraft.getInstance();

        long worldTime =
                client.level != null
                        ? client.level.getGameTime()
                        : 0L;

        float tickDelta =
                client.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        float time = (worldTime % 100L) + tickDelta;

        BannerRenderer.submitPatterns(
                this.sprite,
                matrixStack,
                orderedRenderCommandQueueImpl,
                15728880,
                OverlayTexture.NO_OVERLAY,
                state.flag(),
                time / 100f,
                true,
                state.baseColor(),
                state.resultBannerPatterns(),
                null
        );
        renderDispatcher.renderAllFeatures();
    }

    @Override
    public Class<BannerGuiElementState> getRenderStateClass() {
        return BannerGuiElementState.class;
    }

    @Override
    protected String getTextureLabel() {
        return "Banner GUI Renderer";
    }
}