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

    private static final int YELLOW = 0xFFFFD700;
    private static final int BLACK = 0xE6000000;
    private static final int PANEL = 0xF0151515;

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

    private int panelX, panelY, panelW, panelH, sidebarW = 110, rowH = 20, titleH = 30;

    @Override
    protected void init() {
        panelW = 320;
        int maxRows = 0;
        for (List<Row> list : categories.values()) maxRows = Math.max(maxRows, list.size());
        panelH = titleH + maxRows * rowH + 20;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int cy = panelY + titleH + 4;
        for (String cat : categories.keySet()) {
            boolean isSel = cat.equals(selected);
            this.addDrawableChild(ButtonWidget.builder(
                    Text.literal(cat).formatted(isSel ? Formatting.YELLOW : Formatting.GRAY),
                    b -> { if (this.client != null) this.client.setScreen(new BcMenuScreen(cat)); }
            ).dimensions(panelX + 5, cy, sidebarW - 10, 16).build());
            cy += 18;
        }

        int rx = panelX + sidebarW + 10;
        int ry = panelY + titleH + 4;
        int rowWidth = panelW - sidebarW - 20;
        for (Row row : categories.get(selected)) {
            this.addDrawableChild(ButtonWidget.builder(
                    label(row), b -> {
                        row.set().accept(!row.get().get());
                        b.setMessage(label(row));
                    }
            ).dimensions(rx, ry, rowWidth, 18).build());
            ry += rowH;
        }
    }

    private Text label(Row row) {
        boolean on = row.get().get();
        return Text.literal(row.label() + ": " + (on ? "ON" : "OFF"))
                .formatted(on ? Formatting.GREEN : Formatting.GRAY);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, YELLOW);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BLACK);
        ctx.fill(panelX, panelY, panelX + sidebarW, panelY + panelH, PANEL);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("BITCOIN").formatted(Formatting.YELLOW, Formatting.BOLD),
                panelX + sidebarW / 2, panelY + 8, YELLOW);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("CLIENT").formatted(Formatting.WHITE, Formatting.BOLD),
                panelX + sidebarW / 2, panelY + 19, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
