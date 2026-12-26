package bitcoinclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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
    private static final int SIDEBAR_SEL = 0xFF2A2A00;
    private static final int GREEN = 0xFF55FF55;
    private static final int GRAY = 0xFF555555;

    private record Row(String label, Supplier<Boolean> get, Consumer<Boolean> set) {}

    private final Map<String, List<Row>> categories = new LinkedHashMap<>();
    private String selected = "Visual";

    protected BcMenuScreen() {
        super(Text.of("BitcoinClient"));
        categories.put("Visual", List.of(
                new Row("Freelook", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v),
                new Row("Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v),
                new Row("Better Water", () -> BitcoinClient.betterWaterOn, v -> BitcoinClient.betterWaterOn = v),
                new Row("Better Leaves", () -> BitcoinClient.betterLeavesOn, v -> BitcoinClient.betterLeavesOn = v)
        ));
        categories.put("HUD", List.of(
                new Row("Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v),
                new Row("Durability HUD", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v)
        ));
    }

    private int panelX, panelY, panelW, panelH, sidebarW = 110, rowH = 24, titleH = 30;

    @Override
    protected void init() {
        panelW = 320;
        int maxRows = 0;
        for (List<Row> list : categories.values()) maxRows = Math.max(maxRows, list.size());
        panelH = titleH + maxRows * rowH + 20;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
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

        int cy = panelY + titleH + 6;
        for (String cat : categories.keySet()) {
            if (cat.equals(selected)) {
                ctx.fill(panelX, cy - 3, panelX + sidebarW, cy + 11, SIDEBAR_SEL);
            }
            ctx.drawTextWithShadow(this.textRenderer, Text.literal(cat)
                            .formatted(cat.equals(selected) ? Formatting.YELLOW : Formatting.GRAY),
                    panelX + 10, cy, 0xFFFFFFFF);
            cy += 18;
        }

        int rx = panelX + sidebarW + 10;
        int ry = panelY + titleH + 6;
        for (Row row : categories.get(selected)) {
            boolean on = row.get().get();
            ctx.drawTextWithShadow(this.textRenderer, row.label(), rx, ry + 5, 0xFFFFFFFF);
            int bx = panelX + panelW - 32;
            ctx.fill(bx, ry, bx + 18, ry + 12, on ? GREEN : GRAY);
            ctx.fill(bx, ry, bx + 18, ry + 1, YELLOW);
            ctx.fill(bx, ry + 11, bx + 18, ry + 12, YELLOW);
            ctx.fill(bx, ry, bx + 1, ry + 12, YELLOW);
            ctx.fill(bx + 17, ry, bx + 18, ry + 12, YELLOW);
            ry += rowH;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cy = panelY + titleH + 6;
        for (String cat : categories.keySet()) {
            if (mouseX >= panelX && mouseX <= panelX + sidebarW && mouseY >= cy - 3 && mouseY <= cy + 11) {
                selected = cat;
                return true;
            }
            cy += 18;
        }
        int ry = panelY + titleH + 6;
        int bx = panelX + panelW - 32;
        for (Row row : categories.get(selected)) {
            if (mouseX >= bx && mouseX <= bx + 18 && mouseY >= ry && mouseY <= ry + 12) {
                row.set().accept(!row.get().get());
                return true;
            }
            ry += rowH;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}
