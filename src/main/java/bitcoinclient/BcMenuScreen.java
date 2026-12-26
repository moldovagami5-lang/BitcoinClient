package bitcoinclient;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class BcMenuScreen extends Screen {
    protected BcMenuScreen() { super(Text.of("BitcoinClient")); }

    @Override
    protected void init() {
        int y = this.height / 2 - 90;
        addRow("Minimap", () -> BitcoinClient.minimapOn, v -> BitcoinClient.minimapOn = v, y); y += 24;
        addRow("Armor/Item Durability", () -> BitcoinClient.durabilityOn, v -> BitcoinClient.durabilityOn = v, y); y += 24;
        addRow("Freelook", () -> BitcoinClient.freelookOn, v -> BitcoinClient.freelookOn = v, y); y += 24;
        addRow("Fullbright", () -> BitcoinClient.fullbrightOn, v -> BitcoinClient.fullbrightOn = v, y); y += 24;
        addRow("Better Water", () -> BitcoinClient.betterWaterOn, v -> BitcoinClient.betterWaterOn = v, y); y += 24;
        addRow("Better Leaves", () -> BitcoinClient.betterLeavesOn, v -> BitcoinClient.betterLeavesOn = v, y); y += 32;

        this.addDrawableChild(ButtonWidget.builder(Text.of("Close"), b -> this.close())
                .dimensions(this.width / 2 - 50, y, 100, 20).build());
    }

    private void addRow(String label, java.util.function.Supplier<Boolean> get,
                         java.util.function.Consumer<Boolean> set, int y) {
        this.addDrawableChild(ButtonWidget.builder(
                Text.of(label + ": " + (get.get() ? "ON" : "OFF")),
                b -> {
                    set.accept(!get.get());
                    b.setMessage(Text.of(label + ": " + (get.get() ? "ON" : "OFF")));
                }).dimensions(this.width / 2 - 100, y, 200, 20).build());
    }

    @Override
    public boolean shouldPause() { return false; }
}
