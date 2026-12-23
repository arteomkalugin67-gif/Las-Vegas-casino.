package dev.vegas.casino;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class VegasCasinoClient implements ClientModInitializer {
    private static KeyBinding openCasino;

    @Override
    public void onInitializeClient() {
        openCasino = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.vegas_casino.open",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            KeyBinding.Category.MISC
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openCasino.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new CasinoScreen());
                }
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.getBlockState(hitResult.getBlockPos()).isOf(VegasCasino.SLOT_MACHINE)) {
                if (world.isClient && player == MinecraftClient.getInstance().player) {
                    MinecraftClient.getInstance().setScreen(new CasinoScreen(1));
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("casino").executes(context -> {
                MinecraftClient.getInstance().setScreen(new CasinoScreen());
                return 1;
            }))
        );
    }

    static void sendCommand(String command) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendChatCommand(command);
        }
    }
}
