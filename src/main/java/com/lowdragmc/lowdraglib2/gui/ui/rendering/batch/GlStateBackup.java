package com.lowdragmc.lowdraglib2.gui.ui.rendering.batch;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;

/**
 * A Forge 1.20.1 replacement for NeoForge's {@code GlStateBackup}.
 *
 * <p>1.20.1 has no {@code GlStateManager#_backupGlState} or {@code _restoreGlState}; it keeps its state in
 * package-private caches and has no way to snapshot them. This snapshot reads the current driver state directly and
 * restores it through {@link GlStateManager}'s public setters, so the manager's own caches stay in step with what
 * the driver holds. It is used at the points the UI draw batcher snapshots and replays state.
 */
@OnlyIn(Dist.CLIENT)
public final class GlStateBackup {
    public boolean blendEnabled;
    public int blendSrcRgb, blendDestRgb, blendSrcAlpha, blendDestAlpha;
    public boolean depthEnabled;
    public boolean depthMask;
    public int depthFunc;
    public boolean cullEnabled;
    public boolean polyOffsetFillEnabled;
    public boolean polyOffsetLineEnabled;
    public float polyOffsetFactor, polyOffsetUnits;
    public boolean colorLogicEnabled;
    public int colorLogicOp;
    public boolean stencilEnabled;
    public int stencilFuncFunc, stencilFuncRef, stencilFuncMask, stencilMask;
    public int stencilFail, stencilZFail, stencilZPass;
    public boolean scissorEnabled;
    public boolean colorMaskRed, colorMaskGreen, colorMaskBlue, colorMaskAlpha;

    /**
     * Reads the current GL state into this snapshot.
     */
    public void capture() {
        RenderSystem.assertOnRenderThread();
        blendEnabled = GL11C.glIsEnabled(GL11C.GL_BLEND);
        blendSrcRgb = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_RGB);
        blendDestRgb = GL11C.glGetInteger(GL14C.GL_BLEND_DST_RGB);
        blendSrcAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_ALPHA);
        blendDestAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_DST_ALPHA);

        depthEnabled = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST);
        depthMask = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK);
        depthFunc = GL11C.glGetInteger(GL11C.GL_DEPTH_FUNC);

        cullEnabled = GL11C.glIsEnabled(GL11C.GL_CULL_FACE);

        polyOffsetFillEnabled = GL11C.glIsEnabled(GL11C.GL_POLYGON_OFFSET_FILL);
        polyOffsetLineEnabled = GL11C.glIsEnabled(GL11C.GL_POLYGON_OFFSET_LINE);
        polyOffsetFactor = GL11C.glGetFloat(GL11C.GL_POLYGON_OFFSET_FACTOR);
        polyOffsetUnits = GL11C.glGetFloat(GL11C.GL_POLYGON_OFFSET_UNITS);

        colorLogicEnabled = GL11C.glIsEnabled(GL11C.GL_COLOR_LOGIC_OP);
        colorLogicOp = GL11C.glGetInteger(GL11C.GL_LOGIC_OP_MODE);

        stencilEnabled = GL11C.glIsEnabled(GL11C.GL_STENCIL_TEST);
        stencilFuncFunc = GL11C.glGetInteger(GL11C.GL_STENCIL_FUNC);
        stencilFuncRef = GL11C.glGetInteger(GL11C.GL_STENCIL_REF);
        stencilFuncMask = GL11C.glGetInteger(GL11C.GL_STENCIL_VALUE_MASK);
        stencilMask = GL11C.glGetInteger(GL11C.GL_STENCIL_WRITEMASK);
        stencilFail = GL11C.glGetInteger(GL11C.GL_STENCIL_FAIL);
        stencilZFail = GL11C.glGetInteger(GL11C.GL_STENCIL_PASS_DEPTH_FAIL);
        stencilZPass = GL11C.glGetInteger(GL11C.GL_STENCIL_PASS_DEPTH_PASS);

        scissorEnabled = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST);

        int[] mask = COLOR_MASK_SCRATCH;
        GL11C.glGetIntegerv(GL11C.GL_COLOR_WRITEMASK, mask);
        colorMaskRed = mask[0] != 0;
        colorMaskGreen = mask[1] != 0;
        colorMaskBlue = mask[2] != 0;
        colorMaskAlpha = mask[3] != 0;
    }

    private static final int[] COLOR_MASK_SCRATCH = new int[4];

    /**
     * Restores this snapshot through {@link GlStateManager}'s setters so its caches stay in step with the driver.
     */
    public void apply() {
        RenderSystem.assertOnRenderThread();
        if (blendEnabled) {
            GlStateManager._enableBlend();
        } else {
            GlStateManager._disableBlend();
        }
        GlStateManager._blendFuncSeparate(blendSrcRgb, blendDestRgb, blendSrcAlpha, blendDestAlpha);

        if (depthEnabled) {
            GlStateManager._enableDepthTest();
        } else {
            GlStateManager._disableDepthTest();
        }
        GlStateManager._depthMask(depthMask);
        GlStateManager._depthFunc(depthFunc);

        if (cullEnabled) {
            GlStateManager._enableCull();
        } else {
            GlStateManager._disableCull();
        }

        if (polyOffsetFillEnabled) {
            GlStateManager._enablePolygonOffset();
        } else {
            GlStateManager._disablePolygonOffset();
        }
        if (polyOffsetLineEnabled) {
            GL11C.glEnable(GL11C.GL_POLYGON_OFFSET_LINE);
        } else {
            GL11C.glDisable(GL11C.GL_POLYGON_OFFSET_LINE);
        }
        GlStateManager._polygonOffset(polyOffsetFactor, polyOffsetUnits);

        if (colorLogicEnabled) {
            GlStateManager._enableColorLogicOp();
            GlStateManager._logicOp(colorLogicOp);
        } else {
            GlStateManager._disableColorLogicOp();
        }

        if (stencilEnabled) {
            GL11C.glEnable(GL11C.GL_STENCIL_TEST);
        } else {
            GL11C.glDisable(GL11C.GL_STENCIL_TEST);
        }
        GlStateManager._stencilFunc(stencilFuncFunc, stencilFuncRef, stencilFuncMask);
        GlStateManager._stencilMask(stencilMask);
        GlStateManager._stencilOp(stencilFail, stencilZFail, stencilZPass);

        if (scissorEnabled) {
            GlStateManager._enableScissorTest();
        } else {
            GlStateManager._disableScissorTest();
        }
        GlStateManager._colorMask(colorMaskRed, colorMaskGreen, colorMaskBlue, colorMaskAlpha);
    }
}
