package com.lowdragmc.lowdraglib2.core.mixins.ui.render;

import com.lowdragmc.lowdraglib2.gui.ui.rendering.UIRenderProfiler;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.batch.BatchableRenderTypes;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.batch.DrawBounds;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.batch.UIDrawBatcher;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderType.class)
public abstract class RenderTypeMixin implements BatchableRenderTypes.Holder {
    @Shadow
    @Final
    private boolean sortOnUpload;

    @Unique
    private byte ldlib2$batchClass;
    @Unique
    private @Nullable DrawBounds ldlib2$drawBounds;
    @Unique
    private boolean ldlib2$countingDraw;

    @Override
    public byte ldlib2$batchClass() {
        return ldlib2$batchClass;
    }

    @Override
    public void ldlib2$setBatchClass(byte value) {
        ldlib2$batchClass = value;
    }

    @Override
    public @Nullable DrawBounds ldlib2$drawBounds() {
        return ldlib2$drawBounds;
    }

    @Override
    public void ldlib2$setDrawBounds(@Nullable DrawBounds bounds) {
        ldlib2$drawBounds = bounds;
    }

    /**
     * 1.20.1 has no {@code RenderType#draw(MeshData)}; {@code RenderType#end(BufferBuilder, VertexSorting)} is
     * where a buffer source turns a built mesh into setupRenderState/draw/clearRenderState, so that is the same
     * seam the 1.21 batcher hooks.
     */
    @Inject(method = "end", at = @At("HEAD"), cancellable = true)
    private void ldlib2$enterEnd(BufferBuilder bufferBuilder, VertexSorting sorting, CallbackInfo ci) {
        if (!bufferBuilder.building()) return;
        var type = (RenderType) (Object) this;
        if (UIDrawBatcher.isRecording() && !UIDrawBatcher.isBusy()) {
            if (sortOnUpload) {
                bufferBuilder.setQuadSorting(sorting);
            }
            var rendered = bufferBuilder.end();
            if (UIDrawBatcher.tryRecord(type, rendered)) {
                UIRenderProfiler.onRenderTypeRecorded(type);
                ci.cancel();
                return;
            }
            // Not batchable (or not recordable) right now: replay what was recorded and draw this one in order,
            // exactly as RenderType#end does, since the buffer has already been ended above.
            UIRenderProfiler.onRenderTypeDraw(type);
            try {
                type.setupRenderState();
                try {
                    BufferUploader.drawWithShader(rendered);
                } finally {
                    type.clearRenderState();
                }
            } finally {
                UIRenderProfiler.onRenderTypeDrawEnd();
            }
            ci.cancel();
            return;
        }
        UIRenderProfiler.onRenderTypeDraw(type);
        ldlib2$countingDraw = true;
    }

    @Inject(method = "end", at = @At("RETURN"))
    private void ldlib2$exitEnd(BufferBuilder bufferBuilder, VertexSorting sorting, CallbackInfo ci) {
        if (ldlib2$countingDraw) {
            ldlib2$countingDraw = false;
            UIRenderProfiler.onRenderTypeDrawEnd();
        }
    }
}
