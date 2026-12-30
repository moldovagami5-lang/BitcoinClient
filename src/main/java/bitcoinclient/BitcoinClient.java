package bitcoinclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BitcoinClient implements ClientModInitializer {

    public static boolean alwaysSprintOn = false;
    public static boolean freelookOn = false;
    public static boolean zoomOn = false;

    public static boolean fullbrightOn = false;
    public static boolean titleScreenFxOn = true;

    public static boolean biomeOn = false;
    public static boolean lightLevelOn = false;
    public static boolean dayCounterOn = false;
    public static boolean compassOn = false;
    public static boolean spawnDirOn = false;

    public static boolean durabilityOn = true;
    public static boolean speedHudOn = false;
    public static boolean effectsTimerOn = false;
    public static boolean killCounterOn = false;

    public static boolean minimapOn = true;
    public static boolean sessionTimerOn = false;
    public static boolean fpsOn = false;
    public static boolean clockOn = false;
    public static boolean coordsOn = false;
    public static boolean jumpCoinOn = false;
    public static int jumpCount = 0;

    public static boolean payAlertOn = true;
    public static boolean levelConfettiOn = false;
    public static boolean killFxOn = false;
    public static boolean mobAlertOn = false;
    public static int mobAlertDistance = 32;
    public static boolean lowHealthAlertOn = false;
    public static boolean lowHungerAlertOn = false;
    public static boolean potionEndingAlertOn = false;

    public static int themeIndex = 0;

    public static boolean profitTrackerOn = false;
    public static boolean payConfirmOn = false;
    public static double netProfit = 0;

    private static boolean pendingPayRequested = false;
    public static boolean bypassNextPayConfirm = false;
    private static String pendingPayName = "";
    private static String pendingPayAmount = "";
    private static String pendingPayCommand = "";

    private static boolean menuKeyWasDown = false;
    private static boolean freelookKeyWasDown = false;
    private static boolean jumpKeyWasDown = false;
    private static final List<long[]> coins = new ArrayList<>();
    private static final List<long[]> confetti = new ArrayList<>();
    private static final List<double[]> titleCoins = new ArrayList<>();
    private static long lastTitleSpawn = 0;

    private static double savedGamma = 1.0;
    private static boolean gammaSaved = false;

    private static int savedFov = 70;
    private static boolean fovSaved = false;

    private static Perspective savedPerspective = Perspective.FIRST_PERSON;
    private static boolean perspectiveSaved = false;

    private static long sessionStartMs = 0;

    private static double lastX, lastY, lastZ;
    private static boolean lastPosSet = false;
    private static float currentSpeed = 0f;

    private static int lastLevel = -1;

    private static final Map<Integer, Long> recentlyAttacked = new HashMap<>();
    private static final List<long[]> killFx = new ArrayList<>();
    private static int totalKills = 0;

    private static long mobAlertShownAt = -100000;
    private static boolean mobWasNear = false;
    private static boolean lowHealthArmed = true;
    private static boolean lowHungerArmed = true;
    private static long bigAlertShownAt = -100000;
    private static String bigAlertText = "";
    private static int bigAlertColor = 0xFFFFFFFF;

    private static final Pattern PAID = Pattern.compile(
            "^(\\.?\\w{2,16}) paid you \\$\\h*([\\d.,]+[KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern GOT = Pattern.compile(
            "^SMP\\h*\\u00BB\\h*You received \\$\\h*([\\d.,]+[KMBT]?) from (\\.?\\w{2,16})\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern YOU_PAID = Pattern.compile(
            "^You paid (\\.?\\w{2,16}) \\$\\h*([\\d.,]+[KMBT]?)(\\h*\\(\\+\\$\\h*[\\d.,]+[KMBT]?\\h*tax\\))?\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern YOU_SOLD = Pattern.compile(
            "^.*[Ss]old.*for \\$\\h*([\\d.,]+[KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SELL_AMOUNT = Pattern.compile(
            "^\\$\\h*([\\d.,]+[KMBT]?)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern YOU_BOUGHT = Pattern.compile(
            "^You bought .* for \\$\\h*([\\d.,]+[KMBT]?)\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern PAY_CMD = Pattern.compile(
            "^pay (\\.?\\w{2,16}) ([\\d.,]+[KMBT]?)$", Pattern.CASE_INSENSITIVE);

    private static final long PAY_DURATION = 3500;
    private static String payName = "";
    private static String payAmount = "";
    private static long payStart = -1;

    @Override
    public void onInitializeClient() {
        sessionStartMs = System.currentTimeMillis();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("bcmenu").executes(c -> {
                    openMenu();
                    return 1;
                })));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("bcpaytest").executes(c -> {
                    showPay("Steve", "10M");
                    return 1;
                })));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String line = message.getString().replaceAll("\u00a7.", "").trim();
            if (payAlertOn) {
                Matcher m = PAID.matcher(line);
                if (m.matches()) showPay(m.group(1), m.group(2));
                Matcher g = GOT.matcher(line);
                if (g.matches()) showPay(g.group(2), g.group(1));
            }
            if (profitTrackerOn) {
                Matcher gIn = GOT.matcher(line);
                if (gIn.matches()) netProfit += parseMoney(gIn.group(1));
                Matcher mIn = PAID.matcher(line);
                if (mIn.matches()) netProfit += parseMoney(mIn.group(2));
                Matcher outPay = YOU_PAID.matcher(line);
                if (outPay.matches()) netProfit -= parseMoney(outPay.group(2));
                Matcher sold = YOU_SOLD.matcher(line);
                if (sold.matches()) netProfit += parseMoney(sold.group(1));
                Matcher sellAmt = SELL_AMOUNT.matcher(line);
                if (sellAmt.matches()) netProfit += parseMoney(sellAmt.group(1));
                Matcher bought = YOU_BOUGHT.matcher(line);
                if (bought.matches()) netProfit -= parseMoney(bought.group(1));
            }
        });

        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            if (bypassNextPayConfirm) {
                bypassNextPayConfirm = false;
                return true;
            }
            if (!payConfirmOn) return true;
            Matcher pc = PAY_CMD.matcher(command.trim());
            if (pc.matches()) {
                pendingPayName = pc.group(1);
                pendingPayAmount = pc.group(2);
                pendingPayCommand = command;
                pendingPayRequested = true;
                return false;
            }
            return true;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            recentlyAttacked.put(entity.getId(), System.currentTimeMillis());
            return net.minecraft.util.ActionResult.PASS;
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s2, ctx, mouseX, mouseY, delta) -> {
                    if (titleScreenFxOn) renderTitleOverlay(ctx);
                });
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            checkMenuKey(client);
            applyFullbright(client);
            checkZoomKey(client);
            checkFreelookKey(client);
            applyAlwaysSprint(client);
            checkJumpCoin(client);
            updateSpeed(client);
            checkLevelUp(client);
            checkKills(client);
            checkMobAlert(client);
            checkHealthHunger(client);
            checkPotionEnding(client);
            updateTitleCoins(client);
            checkPendingPay(client);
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
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "payalert"),
                (ctx, tick) -> renderPayAlert(ctx));
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "killfx"),
                (ctx, tick) -> renderKillFx(ctx));
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "confetti"),
                (ctx, tick) -> renderConfetti(ctx));
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "bigalert"),
                (ctx, tick) -> renderBigAlert(ctx));
        HudElementRegistry.addLast(Identifier.of("bitcoinclient", "profittracker"),
                (ctx, tick) -> renderProfitTracker(ctx));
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

    private static void updateSpeed(MinecraftClient client) {
        if (client.player == null) {
            lastPosSet = false;
            return;
        }
        double x = client.player.getX(), y = client.player.getY(), z = client.player.getZ();
        if (lastPosSet) {
            double dx = x - lastX, dy = y - lastY, dz = z - lastZ;
            currentSpeed = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) * 20f;
        }
        lastX = x; lastY = y; lastZ = z;
        lastPosSet = true;
    }

    private static void checkLevelUp(MinecraftClient client) {
        if (client.player == null) return;
        int lvl = client.player.experienceLevel;
        if (lastLevel >= 0 && lvl > lastLevel && levelConfettiOn) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < 40; i++) {
                confetti.add(new long[]{now, (long) (Math.random() * 4000) - 2000, i % 5});
            }
        }
        lastLevel = lvl;
    }

    private static void checkKills(MinecraftClient client) {
        if (client.world == null) return;
        long now = System.currentTimeMillis();
        recentlyAttacked.entrySet().removeIf(e -> now - e.getValue() > 1500);
        List<Integer> toRemove = new ArrayList<>();
        for (Map.Entry<Integer, Long> e : recentlyAttacked.entrySet()) {
            Entity ent = client.world.getEntityById(e.getKey());
            boolean dead = ent == null || ent.isRemoved()
                    || (ent instanceof LivingEntity le && le.getHealth() <= 0f);
            if (dead) {
                totalKills++;
                if (killFxOn) killFx.add(new long[]{now});
                toRemove.add(e.getKey());
            }
        }
        for (Integer id : toRemove) recentlyAttacked.remove(id);
    }

    private static void checkMobAlert(MinecraftClient client) {
        if (!mobAlertOn || client.player == null || client.world == null) return;
        boolean near = false;
        double maxSq = (double) mobAlertDistance * mobAlertDistance;
        for (Entity e : client.world.getEntities()) {
            if (e instanceof LivingEntity && e != client.player
                    && !(e instanceof PlayerEntity)
                    && client.player.squaredDistanceTo(e) <= maxSq) {
                near = true;
                break;
            }
        }
        long now = System.currentTimeMillis();
        if (near && !mobWasNear && now - mobAlertShownAt > 8000) {
            mobAlertShownAt = now;
            fireBigAlert("\u26A0 Mob nearby!", 0xFFFF5555);
            client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 0.6f);
        }
        mobWasNear = near;
    }

    private static void checkHealthHunger(MinecraftClient client) {
        if (client.player == null) return;
        if (lowHealthAlertOn) {
            float hp = client.player.getHealth();
            if (hp <= 6f && lowHealthArmed) {
                lowHealthArmed = false;
                fireBigAlert("\u2764 Low Health!", 0xFFFF3333);
            } else if (hp > 10f) {
                lowHealthArmed = true;
            }
        }
        if (lowHungerAlertOn) {
            int food = client.player.getHungerManager().getFoodLevel();
            if (food <= 6 && lowHungerArmed) {
                lowHungerArmed = false;
                fireBigAlert("\uD83C\uDF57 Low Hunger!", 0xFFFFAA33);
            } else if (food > 10) {
                lowHungerArmed = true;
            }
        }
    }

    private static final java.util.Set<String> warnedEffects = new java.util.HashSet<>();

    private static void checkPotionEnding(MinecraftClient client) {
        if (!potionEndingAlertOn || client.player == null) return;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            String key;
            try {
                key = effect.getEffectType().value().getName().getString();
            } catch (Exception e) {
                key = String.valueOf(effect.hashCode());
            }
            if (effect.getDuration() <= 100 && effect.getDuration() > 0) {
                if (!warnedEffects.contains(key)) {
                    warnedEffects.add(key);
                    fireBigAlert("\u23F3 " + key + " ending!", 0xFFAA88FF);
                }
            } else if (effect.getDuration() > 120) {
                warnedEffects.remove(key);
            }
        }
    }

    private static void fireBigAlert(String text, int color) {
        bigAlertText = text;
        bigAlertColor = color;
        bigAlertShownAt = System.currentTimeMillis();
    }

    private static void renderBigAlert(DrawContext ctx) {
        long t = System.currentTimeMillis() - bigAlertShownAt;
        if (t > 2500) return;
        MinecraftClient client = MinecraftClient.getInstance();
        var font = client.textRenderer;
        int a = t < 300 ? (int) (255 * t / 300f) : (t > 2200 ? (int) (255 * (2500 - t) / 300f) : 255);
        a = Math.max(0, Math.min(255, a));
        int cx = ctx.getScaledWindowWidth() / 2;
        int y = ctx.getScaledWindowHeight() / 3;
        ctx.drawCenteredTextWithShadow(font, bigAlertText, cx, y, (a << 24) | (bigAlertColor & 0xFFFFFF));
    }

    private static void updateTitleCoins(MinecraftClient client) {
        if (!titleScreenFxOn || !(client.currentScreen instanceof TitleScreen)) return;
        long now = System.currentTimeMillis();
        if (now - lastTitleSpawn > 250) {
            lastTitleSpawn = now;
            titleCoins.add(new double[]{Math.random(), -0.05, 0.15 + Math.random() * 0.15});
        }
        for (double[] c : titleCoins) c[1] += c[2] * 0.05;
        titleCoins.removeIf(c -> c[1] > 1.1);
        if (titleCoins.size() > 60) titleCoins.subList(0, titleCoins.size() - 60).clear();
    }

    private static void renderTitleOverlay(DrawContext ctx) {
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack emerald = new ItemStack(Items.EMERALD);
        int i = 0;
        for (double[] c : titleCoins) {
            int x = (int) (c[0] * w) - 8;
            int y = (int) (c[1] * h) - 8;
            ctx.drawItem(i % 2 == 0 ? gold : emerald, x, y);
            i++;
        }

        var font = MinecraftClient.getInstance().textRenderer;
        String text = "\u20BF BITCOIN CLIENT \u20BF";
        int cx = w / 2;
        int y = 8;
        int half = font.getWidth(text) / 2 + 10;
        ctx.fill(cx - half, y - 2, cx + half, y + 12, 0xA0101010);
        ctx.fill(cx - half, y - 2, cx + half, y - 1, 0xFFFFD700);
        ctx.fill(cx - half, y + 11, cx + half, y + 12, 0xFFFFD700);
        ctx.drawCenteredTextWithShadow(font, text, cx, y, 0xFFFFD700);
    }

    private static double parseMoney(String raw) {
        raw = raw.replace(",", "");
        double mult = 1;
        char last = raw.isEmpty() ? ' ' : Character.toUpperCase(raw.charAt(raw.length() - 1));
        if (last == 'K') mult = 1_000;
        else if (last == 'M') mult = 1_000_000;
        else if (last == 'B') mult = 1_000_000_000;
        else if (last == 'T') mult = 1_000_000_000_000.0;
        if (mult != 1) raw = raw.substring(0, raw.length() - 1);
        try {
            return Double.parseDouble(raw) * mult;
        } catch (Exception e) {
            return 0;
        }
    }

    private static String formatMoney(double v) {
        double av = Math.abs(v);
        String sign = v < 0 ? "-" : "";
        if (av >= 1_000_000_000_000.0) return sign + String.format("%.2fT", av / 1_000_000_000_000.0);
        if (av >= 1_000_000_000.0) return sign + String.format("%.2fB", av / 1_000_000_000.0);
        if (av >= 1_000_000.0) return sign + String.format("%.2fM", av / 1_000_000.0);
        if (av >= 1_000.0) return sign + String.format("%.2fK", av / 1_000.0);
        return sign + String.format("%.0f", av);
    }

    private static void renderProfitTracker(DrawContext ctx) {
        if (!profitTrackerOn) return;
        var font = MinecraftClient.getInstance().textRenderer;
        String text = "Profit: " + (netProfit >= 0 ? "+" : "") + "$" + formatMoney(netProfit);
        int color = netProfit >= 0 ? 0xFF55FF55 : 0xFFFF5555;
        int x = ctx.getScaledWindowWidth() / 2;
        int y = 2;
        int half = font.getWidth(text) / 2 + 6;
        ctx.fill(x - half, y, x + half, y + 11, 0xA0101010);
        ctx.drawCenteredTextWithShadow(font, text, x, y + 2, color);
    }

    private static void checkPendingPay(MinecraftClient client) {
        if (!pendingPayRequested) return;
        if (client.currentScreen == null) {
            client.setScreen(new PayConfirmScreen(pendingPayName, pendingPayAmount, pendingPayCommand));
            pendingPayRequested = false;
        }
    }

    private static void renderMinimap(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;
        int size = 70;
        int x0 = ctx.getScaledWindowWidth() - size - 10;
        int y0 = 10;
        ctx.fill(x0 - 2, y0 - 2, x0 + size + 2, y0 + size + 2, 0xB0000000);
        ctx.fill(x0 - 2, y0 - 2, x0 + size + 2, y0 - 1, 0xFFFFD700);
        ctx.fill(x0, y0, x0 + size, y0 + size, 0x4000FF00);
        int cx = x0 + size / 2;
        int cy = y0 + size / 2;
        float yaw = client.player.getYaw() % 360;
        double rad = Math.toRadians(yaw);
        int px = (int) (cx + Math.sin(rad) * 6);
        int py = (int) (cy - Math.cos(rad) * 6);
        ctx.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);

        var font = client.textRenderer;
        ctx.drawCenteredTextWithShadow(font, "N", cx, y0 + 1, 0xFFFF5555);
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
        if (speedHudOn) {
            ctx.drawTextWithShadow(font, String.format("Speed: %.1f b/s", currentSpeed), x, y, 0xFFFF9955);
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
        if (biomeOn) {
            String biomeName = "Unknown";
            try {
                BlockPos pos = client.player.getBlockPos();
                var entry = client.world.getBiome(pos);
                var keyOpt = entry.getKey();
                if (keyOpt.isPresent()) biomeName = keyOpt.get().getValue().getPath();
            } catch (Exception ignored) {}
            ctx.drawTextWithShadow(font, "Biome: " + biomeName, x, y, 0xFF88FFCC);
            y += 10;
        }
        if (lightLevelOn) {
            int light = 0;
            try {
                light = client.world.getLightLevel(client.player.getBlockPos());
            } catch (Exception ignored) {}
            ctx.drawTextWithShadow(font, "Light: " + light, x, y, 0xFFFFFFAA);
            y += 10;
        }
        if (spawnDirOn) {
            long day2 = client.world.getTimeOfDay() / 24000;
            ctx.drawTextWithShadow(font, "Playtime: Day " + day2, x, y, 0xFFCCAAFF);
            y += 10;
        }
        if (killCounterOn) {
            ctx.drawTextWithShadow(font, "Kills: " + totalKills, x, y, 0xFFFF8888);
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
        if (down && !jumpKeyWasDown) {
            jumpCount++;
            if (jumpCoinOn) {
                long now = System.currentTimeMillis();
                for (int i = 0; i < 5; i++) {
                    coins.add(new long[]{now, (long) (Math.random() * 2000) - 1000});
                }
            }
        }
        jumpKeyWasDown = down;
    }

    private static void renderJumpCoins(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        long now = System.currentTimeMillis();
        int cx = ctx.getScaledWindowWidth() / 2;
        int baseY = ctx.getScaledWindowHeight() - 60;
        coins.removeIf(c -> now - c[0] > 900);
        for (long[] c : coins) {
            float t = (now - c[0]) / 900f;
            double seed = c[1] / 1000.0;
            int x = (int) (cx + seed * 40);
            int y = (int) (baseY - Math.sin(t * Math.PI) * (50 + Math.abs(seed) * 20) + t * 25);
            float alpha = 1f - t;
            int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
            int fillColor = (a << 24) | 0xFFD700;
            int borderColor = (a << 24) | 0xFFFFFF00;
            int size = 7;
            ctx.fill(x - size, y - size, x + size, y + size, fillColor);
            ctx.fill(x - size, y - size, x + size, y - size + 1, borderColor);
            ctx.fill(x - size, y + size - 1, x + size, y + size, borderColor);
            ctx.fill(x - size, y - size, x - size + 1, y + size, borderColor);
            ctx.fill(x + size - 1, y - size, x + size, y + size, borderColor);
            var font = client.textRenderer;
            ctx.drawCenteredTextWithShadow(font, "$", x, y - 4, (a << 24) | 0x552200);
        }
    }

    private static void renderKillFx(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        long now = System.currentTimeMillis();
        killFx.removeIf(c -> now - c[0] > 600);
        if (killFx.isEmpty()) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        var font = client.textRenderer;
        for (long[] c : killFx) {
            float t = (now - c[0]) / 600f;
            int y = (int) (cy - 20 - t * 20);
            int a = Math.max(0, Math.min(255, (int) ((1f - t) * 255)));
            ctx.drawCenteredTextWithShadow(font, "+1 Kill", cx, y, (a << 24) | 0xFF5555);
        }
    }

    private static final int[] CONFETTI_COLORS = {0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFFFD700, 0xFFFF55FF};

    private static void renderConfetti(DrawContext ctx) {
        long now = System.currentTimeMillis();
        confetti.removeIf(c -> now - c[0] > 1600);
        if (confetti.isEmpty()) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        for (long[] c : confetti) {
            float t = (now - c[0]) / 1600f;
            double seed = c[1] / 1000.0;
            int x = (int) (cx + seed * 80);
            int y = (int) (30 + t * 260 + Math.sin(t * 10 + seed) * 6);
            int a = Math.max(0, Math.min(255, (int) ((1f - t) * 255)));
            int color = (a << 24) | (CONFETTI_COLORS[(int) c[2]] & 0xFFFFFF);
            ctx.fill(x - 3, y - 3, x + 3, y + 3, color);
        }
    }

    private static void showPay(String who, String amount) {
        payName = who + " paid you";
        payAmount = "$" + amount;
        payStart = System.currentTimeMillis();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) {
            client.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1f, 1f);
            client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 0.7f);
        }
    }

    private static void renderPayAlert(DrawContext ctx) {
        if (payStart < 0) return;
        long t = System.currentTimeMillis() - payStart;
        if (t > PAY_DURATION) return;
        MinecraftClient client = MinecraftClient.getInstance();

        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 4;

        if (t < 200) {
            int flashA = (int) (45 * (1f - t / 200f));
            ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), (flashA << 24) | 0xFFD700);
        }

        float s = t / 1000f;
        ItemStack emerald = new ItemStack(Items.EMERALD);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        for (int i = 0; i < 48; i++) {
            double angle = i * 2.09;
            double speed = 55 + (i % 7) * 20;
            int x = (int) (cx + Math.cos(angle) * speed * s) - 8;
            int y = (int) (cy + Math.sin(angle) * speed * s + 70 * s * s) - 8;
            ctx.drawItem(i % 2 == 0 ? emerald : gold, x, y);
        }

        float p = Math.min(1f, t / 300f) - 1f;
        float scale = 1f + 2.7f * p * p * p + 1.7f * p * p;
        scale *= Math.min(1f, (PAY_DURATION - t) / 300f);
        scale = Math.max(0f, scale);

        var font = client.textRenderer;
        int half = Math.max(font.getWidth(payName), font.getWidth(payAmount) * 2) + 14;

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(cx, cy);
        ctx.getMatrices().scale(scale, scale);

        ctx.fill(-half, -24, half, 28, 0xE0101010);
        ctx.fill(-half, -26, half, -24, 0xFFFFD700);
        ctx.fill(-half, 28, half, 30, 0xFFFFD700);
        ctx.fill(-half - 2, -26, -half, 30, 0xFFFFD700);
        ctx.fill(half, -26, half + 2, 30, 0xFFFFD700);

        ctx.getMatrices().scale(1.1f, 1.1f);
        ctx.drawCenteredTextWithShadow(font, payName, 0, -9, 0xFFFFFFFF);
        ctx.getMatrices().scale(1.5f, 1.5f);
        ctx.drawCenteredTextWithShadow(font, payAmount, 0, 1, 0xFF55FF55);

        ctx.getMatrices().popMatrix();
    }
}
