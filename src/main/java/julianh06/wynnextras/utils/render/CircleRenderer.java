package julianh06.wynnextras.utils.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import julianh06.wynnextras.core.WynnExtras;
import julianh06.wynnextras.utils.WEVec;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Dedicated circle renderer using manual buffer management.
 * This follows the same pattern as WorldRenderTest which is proven to work in 1.21.11.
 */
public class CircleRenderer {
    public static CircleRenderer instance;

    private static final RenderPipeline CIRCLE_PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(WynnExtras.MOD_ID, "pipeline/circle_renderer"))
            .build()
    );

    private static final ByteBufferBuilder allocator = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
    private BufferBuilder buffer;
    private MappableRingBuffer vertexBuffer;

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

    private static final int SEGMENTS = 256;
    private static final float HEIGHT = 0.05f;

    // Queue of circles to render
    private final List<CircleData> circleQueue = new ArrayList<>();

    public static class CircleData {
        public final WEVec location;
        public final double radius;
        public final Color color;

        public CircleData(WEVec location, double radius, Color color) {
            this.location = location;
            this.radius = radius;
            this.color = color;
        }
    }

    /**
     * Queue a circle to be rendered this frame.
     */
    public void queueCircle(WEVec location, double radius, Color color) {
        circleQueue.add(new CircleData(location, radius, color));
    }

    /**
     * Render all queued circles and clear the queue.
     * This should be called from RenderEvents after the WEEvent is posted.
     */
    public void renderQueuedCircles(LevelRenderContext context) {
        if (circleQueue.isEmpty()) {
            return;
        }

        PoseStack matrices = context.poseStack();
        Vec3 camera = context.levelState().cameraRenderState.pos;

        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        if (buffer == null) {
            buffer = new BufferBuilder(allocator, CIRCLE_PIPELINE.getVertexFormatMode(), CIRCLE_PIPELINE.getVertexFormat());
        }

        Matrix4fc posMatrix = matrices.last().pose();

        // Add vertices for all queued circles
        for (CircleData circle : circleQueue) {
            renderCircle(posMatrix, circle.location, circle.radius, circle.color);
        }

        matrices.popPose();

        // Draw all the vertices
        drawCircles(Minecraft.getInstance());

        // Clear the queue for next frame
        circleQueue.clear();
    }

    private void renderCircle(Matrix4fc posMatrix, WEVec location, double radius, Color color) {
        float r = color.getRed() / 255f;
        float g = color.getGreen() / 255f;
        float b = color.getBlue() / 255f;
        float a = color.getAlpha() / 255f;

        float cx = (float) location.x();
        float cy = (float) location.y();
        float cz = (float) location.z();

        double angleStep = 2 * Math.PI / SEGMENTS;

        for (int i = 0; i < SEGMENTS; i++) {
            double angle1 = i * angleStep;
            double angle2 = (i + 1) * angleStep;

            float x1 = cx + (float) (Math.cos(angle1) * radius);
            float z1 = cz + (float) (Math.sin(angle1) * radius);
            float x2 = cx + (float) (Math.cos(angle2) * radius);
            float z2 = cz + (float) (Math.sin(angle2) * radius);

            // Draw outer face (visible from outside)
            buffer.addVertex(posMatrix, x1, cy, z1).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x1, cy + HEIGHT, z1).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x2, cy + HEIGHT, z2).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x2, cy, z2).setColor(r, g, b, a);

            // Draw inner face (visible from inside) - reverse winding order
            buffer.addVertex(posMatrix, x2, cy, z2).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x2, cy + HEIGHT, z2).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x1, cy + HEIGHT, z1).setColor(r, g, b, a);
            buffer.addVertex(posMatrix, x1, cy, z1).setColor(r, g, b, a);
        }
    }

    private void drawCircles(Minecraft client) {
        MeshData builtBuffer = buffer.buildOrThrow();
        MeshData.DrawState drawParameters = builtBuffer.drawState();
        VertexFormat format = drawParameters.format();

        GpuBuffer vertices = upload(drawParameters, format, builtBuffer);
        draw(client, CIRCLE_PIPELINE, builtBuffer, drawParameters, vertices, format);

        if (vertexBuffer != null) {
            vertexBuffer.rotate();
        }
        buffer = null;
    }

    private GpuBuffer upload(MeshData.DrawState drawParameters, VertexFormat format, MeshData builtBuffer) {
        int vertexBufferSize = drawParameters.vertexCount() * format.getVertexSize();

        if (vertexBuffer == null || vertexBuffer.size() < vertexBufferSize) {
            if (vertexBuffer != null) {
                vertexBuffer.close();
            }
            vertexBuffer = new MappableRingBuffer(() -> WynnExtras.MOD_ID + " circle renderer", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, vertexBufferSize);
        }

        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

        try (GpuBuffer.MappedView mappedView = commandEncoder.mapBuffer(vertexBuffer.currentBuffer().slice(0, builtBuffer.vertexBuffer().remaining()), false, true)) {
            MemoryUtil.memCopy(builtBuffer.vertexBuffer(), mappedView.data());
        }

        return vertexBuffer.currentBuffer();
    }

    private void draw(Minecraft client, RenderPipeline pipeline, MeshData builtBuffer, MeshData.DrawState drawParameters, GpuBuffer vertices, VertexFormat format) {
        GpuBuffer indices;
        VertexFormat.IndexType indexType;

        if (pipeline.getVertexFormatMode() == VertexFormat.Mode.QUADS) {
            builtBuffer.sortQuads(allocator, RenderSystem.getProjectionType().vertexSorting());
            indices = pipeline.getVertexFormat().uploadImmediateIndexBuffer(builtBuffer.indexBuffer());
            indexType = builtBuffer.drawState().indexType();
        } else {
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
            indices = shapeIndexBuffer.getBuffer(drawParameters.indexCount());
            indexType = shapeIndexBuffer.type();
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> WynnExtras.MOD_ID + " circle renderer", client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(), client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty())) {
            renderPass.setPipeline(pipeline);

            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);

            renderPass.setVertexBuffer(0, vertices);
            renderPass.setIndexBuffer(indices, indexType);

            renderPass.drawIndexed(0 / format.getVertexSize(), 0, drawParameters.indexCount(), 1);
        }

        builtBuffer.close();
    }

    public void close() {
        allocator.close();
        if (vertexBuffer != null) {
            vertexBuffer.close();
            vertexBuffer = null;
        }
    }
}
