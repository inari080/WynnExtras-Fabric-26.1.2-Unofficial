package julianh06.wynnextras.mixin.Invoker;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface GameRendererInvoker {
    @Invoker("getFov")
    float invokeGetFov();
}
