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
    private static final int GOLD_DARK = 0xFFAA8800;
    private static final int BG = 0xF0101010;
    private static final int SIDEBAR_BG = 0xF01A1A1A;
    private static final int SIDEBAR_SEL = 0xFF2A2500;
    private static final int ROW_BG = 0xFF202020;
    private static final int ON_COLOR = 0xFF3DDC3D;
    private static final int OFF_COLOR = 0xFF4A4A4A;

    private record Row(String label, Supplier<Boolean> get, Consumer<Boolean> set) {}

    private final Map<String, List<Row>> categories = new LinkedHashMap<>();
    private String selected;

    protected BcMenuScreen() {
        this("Visual");
    }

    protected BcMenuScreen(String selected) {
        super(Text.of("BitcoinClient"));
        this.selected = selected;

        categories.put("Visual", List.of(
                new Row("Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v),
                new Row("Freelook (hold C)", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v),
                new Row("Zoom (hold Z)", () -> BitcoinClient.zoomOn, v -> BitcoinClient.zoomOn = v),
                new Row("Jump Coin", () -> BitcoinClient.jumpCoinOn, v -> BitcoinClient.jumpCoinOn = v)
        ));
        categories.put("HUD", List.of(
                new Row("Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v),
                new Row("Durability HUD", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v),
                new Row("Coordinates", () -> BitcoinClient.coordsOn, v -> BitcoinClient.coordsOn = v),
                new Row("FPS Counter", () -> BitcoinClient.fpsOn, v -> BitcoinClient.fpsOn = v),
                new Row("Clock", () -> BitcoinClient.clockOn, v -> BitcoinClient.clockOn = v),
                new Row("Compass", () -> BitcoinClient.compassOn, v -> BitcoinClient.compassOn = v),
                new Row("Session Timer", () -> BitcoinClient.sessionTimerOn, v -> BitcoinClient.sessionTimerOn = v),
                new Row("Day Counter", () -> BitcoinClient.dayCounterOn, v -> BitcoinClient.dayCounterOn = v)
        ));
        categories.put("Player", List.of(
                new Row("Always Sprint", () -> BitcoinClient.alwaysSprintOn, v -> BitcoinClient.alwaysSprintOn = v),
                new Row("Effects Timer", () -> BitcoinClient.effectsTimerOn, v -> BitcoinClient.effectsTimerOn = v)
        ));
    }

    private int panelX, panelY, panelW, panelH, sidebarW = 120, rowH = 24, titleH = 40;

    @Override
    protected void init() {
        panelW = 340;
        int maxRows = 0;
        for (List<Row> list : categories.values()) maxRows = Math.max(maxRows, list.size());
        panelH = titleH + maxRows * rowH + 24;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int cy = panelY + titleH + 8;
        for (String cat : categories.keySet()) {
            boolean isSel = cat.equals(selected);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal((isSel ? "\u25B6 " : "  ") + cat).formatted(isSel ? Formatting.YELLOW : Formatting.GRAY),
                    b -> { if (this.client != null) this.client.setScreen(new BcMenuScreen(cat)); }
            ).dimensions(panelX + 6, cy, sidebarW - 12, 18).build());
            cy += 20;
        }

        int rx = panelX + sidebarW + 16;
        int ry = panelY + titleH + 8;
        int rowWidth = panelW - sidebarW - 32 - 46;
        for (Row row : categories.get(selected)) {
            boolean on = row.get().get();
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(row.label()).formatted(Formatting.WHITE),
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
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(panelX - 3, panelY - 3, panelX + panelW + 3, panelY + panelH + 3, GOLD_DARK);
        ctx.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, GOLD);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BG);

        ctx.fill(panelX, panelY, panelX + panelW, panelY + titleH, 0xFF1C1600);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + titleH - 2, 0xFF2A2200);
        ctx.fill(panelX, panelY + titleH - 2, panelX + panelW, panelY + titleH, GOLD);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("\u20BF BITCOIN CLIENT \u20BF").formatted(Formatting.YELLOW, Formatting.BOLD),
                panelX + panelW / 2, panelY + 14, GOLD);

        ctx.fill(panelX, panelY + titleH, panelX + sidebarW, panelY + panelH, SIDEBAR_BG);
        ctx.fill(panelX + sidebarW - 1, panelY + titleH, panelX + sidebarW, panelY + panelH, GOLD_DARK);

        int cy = panelY + titleH + 8;
        for (String cat : categories.keySet()) {
            if (cat.equals(selected)) {
                ctx.fill(panelX + 2, cy - 2, panelX + sidebarW - 2, cy + 18, SIDEBAR_SEL);
                ctx.fill(panelX + 2, cy - 2, panelX + 4, cy + 18, GOLD);
            }
            cy += 20;
        }

        int ry = panelY + titleH + 8;
        int rowAreaX = panelX + sidebarW + 8;
        int rowAreaW = panelW - sidebarW - 16;
        for (Row row : categories.get(selected)) {
            ctx.fill(rowAreaX, ry - 2, rowAreaX + rowAreaW, ry + 18, ROW_BG);
            boolean on = row.get().get();
            ctx.fill(rowAreaX, ry - 2, rowAreaX + 3, ry + 18, on ? ON_COLOR : OFF_COLOR);
            ry += rowH;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
