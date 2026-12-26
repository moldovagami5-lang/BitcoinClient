package bitcoinclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BcMenuScreen extends Screen {

    private static final int YELLOW = 0xFFFFD700;
    private static final int BLACK = 0xE6000000;
    private static final int PANEL = 0xF0151515;

    protected BcMenuScreen() {
        super(Text.of("BitcoinClient"));
    }

    private int panelX, panelY, panelW, panelH;

    @Override
    protected void init() {
        panelW = 240;
        panelH = 40 + 6 * 24 + 36;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int y = panelY + 44;
        addRow("Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v, y); y += 24;
        addRow("Durability HUD", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v, y); y += 24;
        addRow("Freelook", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v, y); y += 24;
        addRow("Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v, y); y += 24;
        addRow("Better Water", () -> BitcoinClient.betterWaterOn, v -> BitcoinClient.betterWaterOn = v, y); y += 24;
        addRow("Better Leaves", () -> BitcoinClient.betterLeavesOn, v -> BitcoinClient.betterLeavesOn = v, y); y += 32;

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> this.close())
                .dimensions(panelX + panelW / 2 - 40, y, 80, 20).build());
    }

    private void addRow(String label, java.util.function.Supplier<Boolean> get,
                         java.util.function.Consumer<Boolean> set, int y) {
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(label + ": " + (get.get() ? "ON" : "OFF"))
                        .formatted(get.get() ? Formatting.GREEN : Formatting.GRAY),
                b -> {
                    set.accept(!get.get());
                    b.setMessage(Text.literal(label + ": " + (get.get() ? "ON" : "OFF"))
                            .formatted(get.get() ? Formatting.GREEN : Formatting.GRAY));
                }).dimensions(panelX + 15, y, panelW - 30, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, YELLOW);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, BLACK);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 36, PANEL);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("BITCOIN").formatted(Formatting.YELLOW, Formatting.BOLD),
                panelX + panelW / 2, panelY + 8, YELLOW);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("CLIENT").formatted(Formatting.WHITE, Formatting.BOLD),
                panelX + panelW / 2, panelY + 20, 0xFFFFFFFF);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
