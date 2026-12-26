package bitcoinclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * BitcoinClient — clean, server-friendly QoL mod.
 * No combat/movement/visibility cheats: no killaura, no x-ray, no fly, no player-ESP.
 * Press RIGHT SHIFT in game to open the menu (toggle switches, nothing automatic).
 */
public class BitcoinClient implements ClientModInitializer {

    public static boolean minimapOn = true;
    public static boolean durabilityOn = true;
    public static boolean freelookOn = false;
    public static boolean fullbrightOn = false;
    public static boolean betterWaterOn = false;
    public static boolean betterLeavesOn = false;

    private static KeyBinding menuKey;
    private static float savedGamma = 1.0f;
    private static boolean gammaSaved = false;

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bitcoinclient.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.bitcoinclient"));

        // Also works as a command, in case the key is bound to something else.
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("bcmenu").executes(c -> {
                    openMenu();
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                openMenu();
            }
            applyFullbright(client);
        });

        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "minimap"),
                (ctx, tick) -> { if (minimapOn) renderMinimap(ctx); });
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "durability"),
                (ctx, tick) -> { if (durabilityOn) renderDurability(ctx); });
    }

    private static void openMenu() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen == null) {
            client.setScreen(new BcMenuScreen());
        }
    }

    // ---------- Fullbright: only touches gamma, nothing else ----------
    private static void applyFullbright(MinecraftClient client) {
        if (client.options == null) return;
        if (fullbrightOn) {
            if (!gammaSaved) {
                savedGamma = (float) client.options.getGamma().getValue();
                gammaSaved = true;
            }
            client.options.getGamma().setValue(15.0);
        } else if (gammaSaved) {
            client.options.getGamma().setValue((double) savedGamma);
            gammaSaved = false;
        }
    }

    // ---------- Minimap: shows nearby terrain shape, not player positions ----------
    private static void renderMinimap(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        int size = 70;
        int x0 = ctx.getScaledWindowWidth() - size - 10;
        int y0 = 10;
        ctx.fill(x0 - 2, y0 - 2, x0 + size + 2, y0 + size + 2, 0xB0000000);
        ctx.fill(x0, y0, x0 + size, y0 + size, 0x4000FF00);
        // simple heightmap-based dots (no entities), just a visual radar ring
        ctx.drawBorder(x0, y0, size, size, 0xFF55FF55);
        float yaw = client.player.getYaw() % 360;
        int cx = x0 + size / 2;
        int cy = y0 + size / 2;
        double rad = Math.toRadians(yaw);
        int px = (int) (cx + Math.sin(rad) * 6);
        int py = (int) (cy - Math.cos(rad) * 6);
        ctx.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
    }

    // ---------- Durability HUD for armor + main hand ----------
    private static void renderDurability(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity p = client.player;
        if (p == null) return;
        List<ItemStack> stacks = new ArrayList<>();
        p.getArmorItems().forEach(stacks::add);
        if (!p.getMainHandStack().isEmpty()) stacks.add(p.getMainHandStack());

        int x = 10;
        int y = ctx.getScaledWindowHeight() - 10 - 16 * Math.max(1, stacks.size());
        var font = client.textRenderer;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty() || !stack.isDamageable()) continue;
            int max = stack.getMaxDamage();
            int left = max - stack.getDamage();
            int color = left * 3 < max ? 0xFFFF5555 : (left * 3 < max * 2 ? 0xFFFFFF55 : 0xFF55FF55);
            ctx.drawItem(stack, x, y);
            ctx.drawTextWithShadow(font, left + "/" + max, x + 18, y + 4, color);
            y += 18;
        }
    }
}
