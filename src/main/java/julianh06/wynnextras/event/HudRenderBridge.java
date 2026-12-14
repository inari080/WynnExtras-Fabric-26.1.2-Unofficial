package julianh06.wynnextras.event;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

import java.util.concurrent.atomic.AtomicInteger;

public final class HudRenderBridge {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    public static final Event EVENT = new Event();

    private HudRenderBridge() {
    }

    public static final class Event {
        public void register(HudElement element) {
            Identifier id = Identifier.fromNamespaceAndPath("wynnextras", "legacy_hud_" + NEXT_ID.getAndIncrement());
            HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id, element);
        }
    }
}
