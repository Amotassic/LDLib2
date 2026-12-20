package com.lowdragmc.lowdraglib2.test.uitest;

import com.lowdragmc.lowdraglib2.LDLib2;
import com.lowdragmc.lowdraglib2.Platform;
import com.lowdragmc.lowdraglib2.gui.hud.ModularHudLayer;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * A HUD layer above all the others that draws the ModularUI a scenario puts on it, so a scenario can test the
 * real HUD path rather than a screen. Registered in a dev environment only; render thread only.
 */
@Mod.EventBusSubscriber(modid = LDLib2.MOD_ID, value = Dist.CLIENT)
public final class TestHudLayer {
    @Nullable
    private static ModularUI shown;

    private TestHudLayer() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiOverlaysEvent event) {
        if (Platform.isDevEnv()) {
            event.registerAboveAll("ldlib2:uitest_hud", (ModularHudLayer) () -> shown);
        }
    }

    /** Puts {@code ui} on the HUD, removing the one it replaces. */
    static void show(ModularUI ui) {
        hide();
        shown = ui;
    }

    /** Takes the UI off the HUD and removes it; does nothing when there is none. */
    static void hide() {
        var ui = shown;
        shown = null;
        if (ui != null) ui.onRemoved();
    }
}
