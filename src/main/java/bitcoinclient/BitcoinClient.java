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
            client.options.getGamma().setValue(15.0
