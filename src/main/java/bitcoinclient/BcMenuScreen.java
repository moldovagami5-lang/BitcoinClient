package bitcoinclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class BcMenuScreen extends Screen {

    private static final int YELLOW = 0xFFFFD700;
    private static final int BLACK = 0xE6000000;
    private static final int PANEL = 0xF0151515;
    private static final int GREEN = 0xFF55FF55;
    private static final int GRAY = 0xFF555555;

    private record Row(String label, Supplier<Boolean> get, Consumer<Boolean> set) {}
    private final List<Row> rows = new ArrayList<>();

    protected BcMenuScreen() {
        super(Text.of("BitcoinClient"));
        rows.add(new Row("Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v));
        rows.add(new Row("Durability HUD", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v));
        rows.add(new Row("Freelook", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v));
        rows.add(new Row("Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v));
        rows.add(new Row("Better Water", () -> BitcoinClient.betterWaterOn, v -> BitcoinClient.betterWaterOn = v));
        rows.add(new Row("Better Leaves", () -> BitcoinClient.betterLeavesOn, v -> BitcoinClient.betterLeavesOn = v));
    }

    private int panelX, panelY, panelW, panelH, rowH = 26, sidebarW = 110;

    @Override
    protected void init() {
        panelW = 300;
        panelH = 40 + rows.size() * rowH + 10;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        ctx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, YELLOW);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BLACK);

        ctx.fill(panelX, panelY, panelX + sidebarW, panelY + panelH, PANEL);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("BITCOIN").formatted(net.minecraft.util.Formatting.YELLOW, net.minecraft.util.Formatting.BOLD), panelX + sidebarW / 2, panelY + 10, YELLOW);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("CLIENT").formatted(net.minecraft.util.Formatting.WHITE, net.minecraft.util.Formatting.BOLD), panelX + sidebarW / 2, panelY + 20, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("QoL").formatted(net.minecraft.util.Formatting.GRAY), panelX + sidebarW / 2, panelY + 34, 0xFFAAAAAA);

        int rx = panelX + sidebarW + 10;
        int ry = panelY + 10;
        for (Row row : rows) {
            boolean on = row.get().get();
            ctx.drawTextWithShadow(this.textRenderer, row.label(), rx, ry + 8, 0xFFFFFFFF);
            int bx = panelX + panelW - 30;
            ctx.fill(bx, ry + 2, bx + 18, ry + 2 + 14, on ? GREEN : GRAY);
            ctx.drawBorder(bx, ry + 2, 18, 14, YELLOW);
            ry += rowH;
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int ry = panelY + 10;
        int bx = panelX + panelW - 30;
        for (Row row : rows) {
            if (mouseX >= bx && mouseX <= bx + 18 && mouseY >= ry + 2 && mouseY <= ry + 16) {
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
