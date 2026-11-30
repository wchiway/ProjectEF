package moze_intel.projecte.rendering;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.math.Axis;
import java.nio.ByteOrder;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

/** Writes production entity geometry into real CPU buffers; no game window or GPU is created. */
public final class EntityVertexSmoke {
    private static final int LIGHT = 0x00A00070;
    private static final float[][] SPRITE = {
            {-0.5F, 0, 0, 0, 1}, {0.5F, 0, 0, 1, 1}, {0.5F, 1, 0, 1, 0}, {-0.5F, 1, 0, 0, 0}
    };
    private static final float[][] YUE = {
            {0, 0, 0, 0, 0}, {0, 0, 1, 0, 1}, {1, 0, 1, 1, 1}, {1, 0, 0, 1, 0}
    };

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface QuadWriter {
        void write(PoseStack.Pose pose, VertexConsumer consumer, int light);
    }

    public static void main(String[] args) {
        check("sprite", RenderPipelines.ENTITY_CUTOUT, EntitySpriteRenderer::renderQuad, SPRITE, false);
        check("yue", RenderPipelines.ENTITY_TRANSLUCENT, LayerYue::renderQuad, YUE, false);
        check("sprite transformed", RenderPipelines.ENTITY_CUTOUT, EntitySpriteRenderer::renderQuad, SPRITE, true);
        check("yue transformed", RenderPipelines.ENTITY_TRANSLUCENT, LayerYue::renderQuad, YUE, true);
        System.out.println("PASS: sprite and Yue entity buffers; positions/UV/color/light/overlay/pose normals; no window or GPU");
    }

    private static void check(String label, RenderPipeline pipeline, QuadWriter writer, float[][] vertices, boolean transformed) {
        var format = pipeline.getVertexFormat();
        require(format.contains(VertexFormatElement.UV1) && format.contains(VertexFormatElement.NORMAL),
                label + ": test must use an entity format requiring overlay and normal");
        var poseStack = new PoseStack();
        if (transformed) {
            poseStack.translate(2, 3, 4);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90));
            poseStack.scale(2, 3, 0.5F);
        }
        var pose = poseStack.last();
        try (var storage = new ByteBufferBuilder(256)) {
            var builder = new BufferBuilder(storage, pipeline.getVertexFormatMode(), format);
            writer.write(pose, builder, LIGHT);
            try (var mesh = builder.buildOrThrow()) {
                require(mesh.drawState().vertexCount() == 4, label + ": expected one quad");
                var data = mesh.vertexBuffer().order(ByteOrder.nativeOrder());
                for (int vertex = 0; vertex < 4; vertex++) {
                    int base = vertex * format.getVertexSize();
                    float[] expected = vertices[vertex];
                    var position = pose.pose().transformPosition(new Vector3f(expected[0], expected[1], expected[2]));
                    int offset = base + format.getOffset(VertexFormatElement.POSITION);
                    require(Math.abs(data.getFloat(offset) - position.x) < 0.0001F
                                    && Math.abs(data.getFloat(offset + 4) - position.y) < 0.0001F
                                    && Math.abs(data.getFloat(offset + 8) - position.z) < 0.0001F,
                            label + ": changed vertex position");
                    offset = base + format.getOffset(VertexFormatElement.UV0);
                    require(data.getFloat(offset) == expected[3] && data.getFloat(offset + 4) == expected[4], label + ": changed UV");
                    offset = base + format.getOffset(VertexFormatElement.COLOR);
                    int redBlue = vertices == YUE ? 0 : 255;
                    require(Byte.toUnsignedInt(data.get(offset)) == redBlue && Byte.toUnsignedInt(data.get(offset + 1)) == 255
                                    && Byte.toUnsignedInt(data.get(offset + 2)) == redBlue && Byte.toUnsignedInt(data.get(offset + 3)) == 255,
                            label + ": changed color");
                    offset = base + format.getOffset(VertexFormatElement.UV1);
                    require(Short.toUnsignedInt(data.getShort(offset)) == (OverlayTexture.NO_OVERLAY & 65535)
                                    && Short.toUnsignedInt(data.getShort(offset + 2)) == (OverlayTexture.NO_OVERLAY >>> 16),
                            label + ": incorrect overlay");
                    offset = base + format.getOffset(VertexFormatElement.UV2);
                    require(Short.toUnsignedInt(data.getShort(offset)) == (LIGHT & 65535)
                                    && Short.toUnsignedInt(data.getShort(offset + 2)) == (LIGHT >>> 16), label + ": changed light");
                    offset = base + format.getOffset(VertexFormatElement.NORMAL);
                    var normal = transformed ? new Vector3f(-1, 0, 0) : new Vector3f(0, 1, 0);
                    require(Math.abs(data.get(offset) - normal.x * 127) <= 1
                                    && Math.abs(data.get(offset + 1) - normal.y * 127) <= 1
                                    && Math.abs(data.get(offset + 2) - normal.z * 127) <= 1,
                            label + ": normal did not follow pose rotation/scale");
                }
            }
        }
    }
}
