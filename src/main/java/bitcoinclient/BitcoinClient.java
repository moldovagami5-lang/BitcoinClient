package bitcoinclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BitcoinClient implements ClientModInitializer {

    public static boolean fullbrightOn = false;
    public static boolean freelookOn = false;
    public static boolean zoomOn = false;
    public static boolean jumpCoinOn = false;

    public static boolean minimapOn = true;
    public static boolean durabilityOn = true;
    public static boolean coordsOn = false;
    public static boolean fpsOn = false;
    public static boolean clockOn = false;
    public static boolean compassOn = false;
    public static boolean sessionTimerOn = false;
    public static boolean dayCounterOn = false;

    public static boolean alwaysSprintOn = false;
    public static boolean effectsTimerOn = false;

    private static boolean menuKeyWasDown = false;
    private static boolean zoomKeyWasDown = false;
    private static boolean freelookKeyWasDown = false;
    private static boolean jumpKeyWasDown = false;
    private static final java.util.List<long[]> coins = new java.util.ArrayList<>();

    private static double savedGamma = 1.0;
    private static boolean gammaSaved = false;

    private static int savedFov = 70;
    private static boolean fovSaved = false;

    private static Perspective savedPerspective = Perspective.FIRST_PERSON;
    private static boolean perspectiveSaved = false;

    private static long sessionStartMs = 0;

    @Override
    public void onInitializeClient() {
        sessionStartMs = System.currentTimeMillis();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("bcmenu").executes(c -> {
                    openMenu();
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            checkMenuKey(client);
            applyFullbright(client);
            checkZoomKey(client);
            checkFreelookKey(client);
            applyAlwaysSprint(client);
            checkJumpCoin(client);
        });

        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "minimap"),
                (ctx, tick) -> { if (minimapOn) renderMinimap(ctx); });
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "durability"),
                (ctx, tick) -> { if (durabilityOn) renderDurability(ctx); });
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "infohud"),
                (ctx, tick) -> renderInfoHud(ctx));
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "effects"),
                (ctx, tick) -> { if (effectsTimerOn) renderEffects(ctx); });
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "jumpcoin"),
                (ctx, tick) -> { if (jumpCoinOn) renderJumpCoins(ctx); });
    }

    private static void openMenu() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen == null) {
            client.setScreen(new BcMenuScreen());
        }
    }

    private static void checkMenuKey(MinecraftClient client) {
        if (client.getWindow() == null) return;
        boolean down = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (down && !menuKeyWasDown) openMenu();
        menuKeyWasDown = down;
    }

    private static void applyFullbright(MinecraftClient client) {
        if (client.options == null) return;
        if (fullbrightOn) {
            if (!gammaSaved) {
                savedGamma = client.options.getGamma().getValue();
                gammaSaved = true;
            }
            client.options.getGamma().setValue(15.0);
        } else if (gammaSaved) {
            client.options.getGamma().setValue(savedGamma);
            gammaSaved = false;
        }
    }

    private static void checkZoomKey(MinecraftClient client) {
        if (!zoomOn || client.getWindow() == null || client.options == null) {
            if (fovSaved) {
                client.options.getFov().setValue(savedFov);
                fovSaved = false;
            }
            return;
        }
        boolean down = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_Z);
        if (down) {
            if (!fovSaved) {
                savedFov = client.options.getFov().getValue();
                fovSaved = true;
            }
            client.options.getFov().setValue(Math.max(10, savedFov / 4));
        } else if (fovSaved) {
            client.options.getFov().setValue(savedFov);
            fovSaved = false;
        }
        zoomKeyWasDown = down;
    }

    private static void checkFreelookKey(MinecraftClient client) {
        if (!freelookOn || client.getWindow() == null || client.options == null) {
            if (perspectiveSaved) {
                client.options.setPerspective(savedPerspective);
                perspectiveSaved = false;
            }
            return;
        }
        boolean down = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_C);
        if (down) {
            if (!perspectiveSaved) {
                savedPerspective = client.options.getPerspective();
                perspectiveSaved = true;
            }
            client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else if (perspectiveSaved) {
            client.options.setPerspective(savedPerspective);
            perspectiveSaved = false;
        }
        freelookKeyWasDown = down;
    }

    private static void applyAlwaysSprint(MinecraftClient client) {
        if (!alwaysSprintOn || client.player == null) return;
        if (!client.player.isSneaking()) {
            client.player.setSprinting(true);
        }
    }

    private static void renderMinimap(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        int size = 70;
        int x0 = ctx.getScaledWindowWidth() - size - 10;
        int y0 = 10;
        ctx.fill(x0 - 2, y0 - 2, x0 + size + 2, y0 + size + 2, 0xB0000000);
        ctx.fill(x0, y0, x0 + size, y0 + size, 0x4000FF00);
        int cx = x0 + size / 2;
        int cy = y0 + size / 2;
        float yaw = client.player.getYaw() % 360;
        double rad = Math.toRadians(yaw);
        int px = (int) (cx + Math.sin(rad) * 6);
        int py = (int) (cy - Math.cos(rad) * 6);
        ctx.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
    }

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private static void renderDurability(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity p = client.player;
        if (p == null) return;
        List<ItemStack> stacks = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = p.getEquippedStack(slot);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        if (!p.getMainHandStack().isEmpty()) stacks.add(p.getMainHandStack());

        int x = 10;
        int y = ctx.getScaledWindowHeight() - 10 - 18 * Math.max(1, stacks.size());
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

    private static void renderInfoHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        var font = client.textRenderer;
        int x = 10, y = 10;

        if (coordsOn) {
            String s = String.format("XYZ: %.0f / %.0f / %.0f",
                    client.player.getX(), client.player.getY(), client.player.getZ());
            ctx.drawTextWithShadow(font, s, x, y, 0xFFFFFFFF);
            y += 10;
        }
        if (fpsOn) {
            ctx.drawTextWithShadow(font, "FPS: " + client.getCurrentFps(), x, y, 0xFFFFFF55);
            y += 10;
        }
        if (clockOn) {
            String real = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            long t = client.world.getTimeOfDay() % 24000;
            int hour = (int) (((t / 1000) + 6) % 24);
            int minute = (int) ((t % 1000) * 60 / 1000);
            ctx.drawTextWithShadow(font, String.format("Real: %s  Game: %02d:%02d", real, hour, minute), x, y, 0xFF55FFFF);
            y += 10;
        }
        if (compassOn) {
            float yaw = ((client.player.getYaw() % 360) + 360) % 360;
            String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE", "S"};
            String dir = dirs[(int) Math.round(yaw / 45.0)];
            ctx.drawTextWithShadow(font, "Facing: " + dir, x, y, 0xFFAAAAFF);
            y += 10;
        }
        if (sessionTimerOn) {
            long secs = (System.currentTimeMillis() - sessionStartMs) / 1000;
            ctx.drawTextWithShadow(font, String.format("Session: %02d:%02d:%02d", secs / 3600, (secs / 60) % 60, secs % 60), x, y, 0xFFFFAA55);
            y += 10;
        }
        if (dayCounterOn) {
            long day = client.world.getTimeOfDay() / 24000;
            ctx.drawTextWithShadow(font, "Day: " + day, x, y, 0xFF55FF55);
            y += 10;
        }
    }

    private static void renderEffects(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        PlayerEntity p = client.player;
        if (p == null) return;
        var font = client.textRenderer;
        int x = ctx.getScaledWindowWidth() - 120;
        int y = 90;
        for (StatusEffectInstance effect : p.getStatusEffects()) {
            int seconds = effect.getDuration() / 20;
            String name;
            try {
                name = effect.getEffectType().value().getName().getString();
            } catch (Exception e) {
                name = "Effect";
            }
            ctx.drawTextWithShadow(font, name + " " + (seconds / 60) + ":" + String.format("%02d", seconds % 60),
                    x, y, 0xFFCCCCFF);
            y += 10;
        }
    }

    private static void checkJumpCoin(MinecraftClient client) {
        if (client.getWindow() == null) return;
        boolean down = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_SPACE);
        if (jumpCoinOn && down && !jumpKeyWasDown && client.player != null && client.player.isOnGround()) {
            coins.add(new long[]{System.currentTimeMillis()});
        }
        jumpKeyWasDown = down;
    }

    private static void renderJumpCoins(DrawContext ctx) {
        long now = System.currentTimeMillis();
        int cx = ctx.getScaledWindowWidth() / 2;
        int groundY = ctx.getScaledWindowHeight() / 2 + 40;
        coins.removeIf(c -> now - c[0] > 700);
        for (long[] c : coins) {
            float t = (now - c[0]) / 700f;
            int y = (int) (groundY - Math.sin(t * Math.PI) * 30);
            float alpha = 1f - t;
            int color = ((int) (alpha * 255) << 24) | 0xFFD700;
            int size = 8;
            ctx.fill(cx - size, y - size, cx + size, y + size, color);
                        int bc = 0xFFFFFF00;
            ctx.fill(cx - size, y - size, cx + size, y - size + 1, bc);
            ctx.fill(cx - size, y + size - 1, cx + size, y + size, bc);
            ctx.fill(cx - size, y - size, cx - size + 1, y + size, bc);
            ctx.fill(cx + size - 1, y - size, cx + size, y + size, bc);
        }
    }
}
