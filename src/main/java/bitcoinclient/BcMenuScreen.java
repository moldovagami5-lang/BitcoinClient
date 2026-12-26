package bitcoinclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BcMenuScreen extends Screen {

    private static final int GOLD = 0xFFFFD700;
    private static final int GOLD_MID = 0xB0FFD700;
    private static final int GOLD_DARK = 0xFFAA8800;
    private static final int BG = 0xF0101010;
    private static final int SIDEBAR_BG = 0xF01A1A1A;
    private static final int SIDEBAR_SEL = 0xFF2A2500;
    private static final int ROW_BG = 0xFF202020;
    private static final int ON_COLOR = 0xFF3DDC3D;
    private static final int OFF_COLOR = 0xFF4A4A4A;

    private static final int VISIBLE_ROWS = 5;

    private record Row(String icon, String label, Supplier<Boolean> get, Consumer<Boolean> set) {}

    private final Map<String, List<Row>> categories = new LinkedHashMap<>();
    private final Map<String, String> categoryIcons = new LinkedHashMap<>();
    private String selected;
    private int scroll;

    protected BcMenuScreen() {
        this("Visual", 0);
    }

    protected BcMenuScreen(String selected) {
        this(selected, 0);
    }

    protected BcMenuScreen(String selected, int scroll) {
        super(Text.of("BitcoinClient"));
        this.selected = selected;
        this.scroll = scroll;

        categoryIcons.put("Visual", "\u2728");
        categoryIcons.put("HUD", "\uD83D\uDCCA");
        categoryIcons.put("Player", "\uD83E\uDDCD");
        categoryIcons.put("Alerts", "\uD83D\uDD14");

        categories.put("Visual", List.of(
                new Row("\u2728", "Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v),
                new Row("\uD83D\uDD12", "Freelook (hold C)", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v),
                new Row("\uD83D\uDD0D", "Zoom (hold Z)", () -> BitcoinClient.zoomOn, v -> BitcoinClient.zoomOn = v),
                new Row("\uD83E\uDE99", "Jump Coin", () -> BitcoinClient.jumpCoinOn, v -> BitcoinClient.jumpCoinOn = v)
        ));
        categories.put("HUD", List.of(
                new Row("\uD83D\uDDFA", "Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v),
                new Row("\uD83D\uDEE1", "Durability HUD", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v),
                new Row("\uD83D\uDCCD", "Coordinates", () -> BitcoinClient.coordsOn, v -> BitcoinClient.coordsOn = v),
                new Row("\u23F1", "FPS Counter", () -> BitcoinClient.fpsOn, v -> BitcoinClient.fpsOn = v),
                new Row("\uD83D\uDD52", "Clock", () -> BitcoinClient.clockOn, v -> BitcoinClient.clockOn = v),
                new Row("\uD83E\uDDED", "Compass", () -> BitcoinClient.compassOn, v -> BitcoinClient.compassOn = v),
                new Row("\u23F3", "Session Timer", () -> BitcoinClient.sessionTimerOn, v -> BitcoinClient.sessionTimerOn = v),
                new Row("\uD83D\uDCC6", "Day Counter", () -> BitcoinClient.dayCounterOn, v -> BitcoinClient.dayCounterOn = v),
                new Row("\uD83D\uDC9F", "Speed HUD", () -> BitcoinClient.speedHudOn, v -> BitcoinClient.speedHudOn = v)
        ));
        categories.put("Player", List.of(
                new Row("\uD83D\uDC5F", "Always Sprint", () -> BitcoinClient.alwaysSprintOn, v -> BitcoinClient.alwaysSprintOn = v),
                new Row("\uD83E\uDDEA", "Effects Timer", () -> BitcoinClient.effectsTimerOn, v -> BitcoinClient.effectsTimerOn = v),
                new Row("\u2694", "Kill FX", () -> BitcoinClient.killFxOn, v -> BitcoinClient.killFxOn = v)
        ));
        categories.put("Alerts", List.of(
                new Row("\uD83D\uDCB0", "Pay Alert", () -> BitcoinClient.payAlertOn, v -> BitcoinClient.payAlertOn = v),
                new Row("\uD83C\uDF89", "Level Up Confetti", () -> BitcoinClient.levelConfettiOn, v -> BitcoinClient.levelConfettiOn = v)
        ));
    }

    private int panelX, panelY, panelW, panelH, sidebarW = 130, rowH = 24, titleH = 44;

    @Override
    protected void init() {
        panelW = 350;
        panelH = titleH + VISIBLE_ROWS * rowH + 24;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int cy = panelY + titleH + 8;
        for (String cat : categories.keySet()) {
            boolean isSel = cat.equals(selected);
            String icon = categoryIcons.getOrDefault(cat, "");
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal((isSel ? "\u25B6 " : "  ") + icon + " " + cat)
                            .formatted(isSel ? Formatting.YELLOW : Formatting.GRAY),
                    b -> { if (this.client != null) this.client.setScreen(new BcMenuScreen(cat, 0)); }
            ).dimensions(panelX + 6, cy, sidebarW - 12, 18).build());
            cy += 20;
        }

        List<Row> all = categories.get(selected);
        int maxScroll = Math.max(0, all.size() - VISIBLE_ROWS);
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        List<Row> visible = all.subList(scroll, Math.min(all.size(), scroll + VISIBLE_ROWS));

        int rx = panelX + sidebarW + 16;
        int ry = panelY + titleH + 8;
        int rowWidth = panelW - sidebarW - 32 - 46;
        for (Row row : visible) {
            boolean on = row.get().get();
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(row.icon() + "  " + row.label()).formatted(Formatting.WHITE),
                    b -> {}
            ).dimensions(rx, ry, rowWidth, 18).build()).active = false;

            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(on ? "ON" : "OFF").formatted(on ? Formatting.GREEN : Formatting.GRAY),
                    b -> {
                        row.set().accept(!row.get().get());
                        b.setMessage(Text.literal(row.get().get() ? "ON" : "OFF")
                                .formatted(row.get().get() ? Formatting.GREEN : Formatting.GRAY));
                    }
            ).dimensions(rx + rowWidth + 6, ry, 40, 18).build());
            ry += rowH;
        }

        if (all.size() > VISIBLE_ROWS) {
            int arrowX = panelX + panelW - 20;
            int arrowY = panelY + titleH + 4;
            final int finalScroll = scroll;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("\u25B2"), b -> {
                        if (this.client != null) this.client.setScreen(new BcMenuScreen(selected, finalScroll - 1));
                    }).dimensions(arrowX, arrowY, 14, 14).build())
                    .active = scroll > 0;
            this.addDrawableChild(ButtonWidget.builder(Text.literal("\u25BC"), b -> {
                        if (this.client != null) this.client.setScreen(new BcMenuScreen(selected, finalScroll + 1));
                    }).dimensions(arrowX, panelY + panelH - 24, 14, 14).build())
                    .active = scroll < maxScroll;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        List<Row> all = categories.get(selected);
        if (all.size() > VISIBLE_ROWS
                && mouseX >= panelX + sidebarW && mouseX <= panelX + panelW
                && mouseY >= panelY + titleH && mouseY <= panelY + panelH) {
            int maxScroll = Math.max(0, all.size() - VISIBLE_ROWS);
            int newScroll = scroll - (int) Math.signum(verticalAmount);
            newScroll = Math.max(0, Math.min(newScroll, maxScroll));
            if (newScroll != scroll && this.client != null) {
                this.client.setScreen(new BcMenuScreen(selected, newScroll));
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void glowBorder(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0x60FFD700);
        ctx.fill(x - 2, y - 2, x + w + 2, y + h + 2, GOLD_MID);
        ctx.fill(x - 1, y - 1, x + w + 1, y + h + 1, GOLD);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        glowBorder(ctx, panelX, panelY, panelW, panelH);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BG);

        ctx.fill(panelX, panelY, panelX + panelW, panelY + titleH, 0xFF1C1600);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + titleH - 3, 0xFF2A2200);
        ctx.fill(panelX, panelY + titleH - 3, panelX + panelW, panelY + titleH, GOLD);
        ctx.fill(panelX, panelY + titleH - 1, panelX + panelW, panelY + titleH, GOLD_DARK);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("\u20BF BITCOIN CLIENT \u20BF").formatted(Formatting.YELLOW, Formatting.BOLD),
                panelX + panelW / 2, panelY + 10, GOLD);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("- QoL mod -").formatted(Formatting.GRAY),
                panelX + panelW / 2, panelY + 24, 0xFFAAAAAA);

        ctx.fill(panelX, panelY + titleH, panelX + sidebarW, panelY + panelH, SIDEBAR_BG);
        ctx.fill(panelX + sidebarW - 2, panelY + titleH, panelX + sidebarW, panelY + panelH, GOLD_DARK);
        ctx.fill(panelX + sidebarW - 1, panelY + titleH, panelX + sidebarW, panelY + panelH, GOLD);

        int cy = panelY + titleH + 8;
        for (String cat : categories.keySet()) {
            if (cat.equals(selected)) {
                ctx.fill(panelX + 2, cy - 2, panelX + sidebarW - 3, cy + 18, SIDEBAR_SEL);
                ctx.fill(panelX + 2, cy - 2, panelX + 5, cy + 18, GOLD);
            }
            cy += 20;
        }

        List<Row> all = categories.get(selected);
        List<Row> visible = all.subList(scroll, Math.min(all.size(), scroll + VISIBLE_ROWS));
        int ry = panelY + titleH + 8;
        int rowAreaX = panelX + sidebarW + 8;
        int rowAreaW = panelW - sidebarW - 16;
        for (Row row : visible) {
            ctx.fill(rowAreaX, ry - 2, rowAreaX + rowAreaW, ry + 18, ROW_BG);
            ctx.fill(rowAreaX, ry - 2, rowAreaX + rowAreaW, ry - 1, 0x30FFD700);
            boolean on = row.get().get();
            ctx.fill(rowAreaX, ry - 2, rowAreaX + 3, ry + 18, on ? ON_COLOR : OFF_COLOR);
            ry += rowH;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
