package net.alek.enderchestplus.client.screen;

import net.alek.enderchestplus.networking.SortEnderChestPayload;
import net.alek.enderchestplus.screen.SoundedEnderChestScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

public class EnderChestScreen extends HandledScreen<SoundedEnderChestScreenHandler> {

    private static final int PANEL_COLOR = 0x60141527;   // dark navy, slightly transparent
    private static final int LINE_COLOR = 0xFF2C3454;    // lighter navy-gray for grid lines / borders
    private static final int TITLE_COLOR = 0xFFE8E8F0;   // light gray/white
    private static final int BRAND_NAME_COLOR = 0xFFE066E0; // magenta/pink for "Ender Chest"
    private static final int BRAND_PLUS_COLOR = 0xFF55E055;  // green for the "+"

    public EnderChestScreen(SoundedEnderChestScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);

        int rows = handler.getRows();
        this.backgroundHeight = 114 + rows * 18;
        this.playerInventoryTitleY = this.backgroundHeight - 94;
    }

    @Override
    protected void init() {
        super.init();

        int buttonWidth = 60;
        int buttonHeight = 16;
        int buttonX = this.x + (this.backgroundWidth - buttonWidth) / 2;
        int buttonY = this.y - buttonHeight - 4;

        this.addDrawableChild(new BorderedButton(
                buttonX, buttonY, buttonWidth, buttonHeight,
                Text.literal("Sort"),
                button -> ClientPlayNetworking.send(new SortEnderChestPayload())
        ));
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int panelX = this.x;
        int panelY = this.y;

        // Main panel fill
        context.fill(panelX, panelY, panelX + this.backgroundWidth, panelY + this.backgroundHeight, PANEL_COLOR);

        // Outer border, two passes for a touch more weight than the inner grid lines
        context.drawBorder(panelX, panelY, this.backgroundWidth, this.backgroundHeight, LINE_COLOR);
        context.drawBorder(panelX - 1, panelY - 1, this.backgroundWidth + 2, this.backgroundHeight + 2, LINE_COLOR);

        // Thin grid divider lines, one per slot — no separate fill, just outlines over the shared panel color
        for (Slot slot : this.handler.slots) {
            int slotX = panelX + slot.x - 1;
            int slotY = panelY + slot.y - 1;
            context.drawBorder(slotX, slotY, 18, 18, LINE_COLOR);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, TITLE_COLOR, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, TITLE_COLOR, false);


        String brandName = "Ender Chest";
        String brandPlus = "+";
        int nameWidth = this.textRenderer.getWidth(brandName);
        int plusWidth = this.textRenderer.getWidth(brandPlus);
        int totalWidth = nameWidth + plusWidth;

        int brandX = this.backgroundWidth - totalWidth - 6;
        int brandY = 6;

        context.drawText(this.textRenderer, Text.literal(brandName), brandX, brandY, BRAND_NAME_COLOR, false);
        context.drawText(this.textRenderer, Text.literal(brandPlus), brandX + nameWidth, brandY, BRAND_PLUS_COLOR, false);
    }

    private static class BorderedButton extends ButtonWidget {

        protected BorderedButton(int x, int y, int width, int height, Text message, PressAction onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION_SUPPLIER);
        }

        @Override
        public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            if (this.isHovered()) {
                context.fill(getX(), getY(), getX() + this.width, getY() + this.height, 0x40FFFFFF);
            }

            context.drawBorder(getX(), getY(), this.width, this.height, LINE_COLOR);

            int textColor = this.active ? 0xFFFFFFFF : 0xFFA0A0A0;
            context.drawCenteredTextWithShadow(
                    net.minecraft.client.MinecraftClient.getInstance().textRenderer,
                    this.getMessage(),
                    getX() + this.width / 2,
                    getY() + (this.height - 8) / 2,
                    textColor
            );
        }
    }
}