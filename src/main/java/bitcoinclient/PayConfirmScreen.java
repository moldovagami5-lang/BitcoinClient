package bitcoinclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class PayConfirmScreen extends Screen {
    private final String targetName;
    private final String amount;
    private final String fullCommand;

    protected PayConfirmScreen(String targetName, String amount, String fullCommand) {
        super(Text.of("Confirm Payment"));
        this.targetName = targetName;
        this.amount = amount;
        this.fullCommand = fullCommand;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Accept").formatted(Formatting.GREEN),
                b -> {
                    MinecraftClient client = MinecraftClient.getInstance();
                    BitcoinClient.bypassNextPayConfirm = true;
                    if (client.player != null && client.player.networkHandler != null) {
                        client.player.networkHandler.sendChatCommand(fullCommand);
                    }
                    this.close();
                }
        ).dimensions(cx - 85, cy + 40, 80, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal("Refuse").formatted(Formatting.RED),
                b -> this.close()
        ).dimensions(cx + 5, cy + 40, 80, 20).build());
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0xB0000000);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int w = 220, h = 120;
        ctx.fill(cx - w / 2 - 2, cy - h / 2 - 2, cx + w / 2 + 2, cy + h / 2 + 2, 0xFFFFD700);
        ctx.fill(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, 0xF0101010);

        ctx.drawItem(new ItemStack(Items.PLAYER_HEAD), cx - 16, cy - h / 2 + 10);

        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Send payment?").formatted(Formatting.YELLOW, Formatting.BOLD),
                cx, cy - h / 2 + 36, 0xFFFFD700);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("To: " + targetName), cx, cy - 10, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("Amount: $" + amount).formatted(Formatting.GREEN), cx, cy + 4, 0xFF55FF55);

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
