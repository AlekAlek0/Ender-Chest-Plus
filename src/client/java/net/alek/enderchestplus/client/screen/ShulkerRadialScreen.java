package net.alek.enderchestplus.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alek.enderchestplus.client.EnderChestPlusClient;
import net.alek.enderchestplus.networking.ShulkerPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import org.joml.Matrix4f;

import java.util.List;

public class ShulkerRadialScreen extends Screen {

    private static final int INNER_RADIUS = 28;
    private static final int OUTER_RADIUS = 85;
    private static final int SEGMENTS_PER_WEDGE = 12;

    private int selectedIndex = -1;

    public ShulkerRadialScreen() {
        super(Text.literal("Ender Chest Radial"));
    }

    private List<ShulkerPayloads.ShulkerEntry> entries() {
        return EnderChestPlusClient.getCurrentShulkerList();
    }

    @Override
    protected void init() {
        // No widgets — purely mouse-angle driven
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);

        List<ShulkerPayloads.ShulkerEntry> list = entries();
        int count = list.size();
        if (count == 0) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("No shulker boxes in ender chest"),
                    this.width / 2, this.height / 2, 0xFFFFFFFF
            );
            return;
        }

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        selectedIndex = getWedgeUnderMouse(mouseX, mouseY, centerX, centerY, count);

        for (int i = 0; i < count; i++) {
            double startAngle = (2 * Math.PI * i) / count - (Math.PI / 2) - (Math.PI / count);
            double endAngle = startAngle + (2 * Math.PI / count);

            boolean hovered = (i == selectedIndex);
            int color = hovered ? 0xCCFFFFFF : 0x88555555;

            drawWedge(context, centerX, centerY, INNER_RADIUS, OUTER_RADIUS, startAngle, endAngle, color);
        }

        int midRadius = (INNER_RADIUS + OUTER_RADIUS) / 2;
        for (int i = 0; i < count; i++) {
            double midAngle = (2 * Math.PI * i) / count - (Math.PI / 2);
            int iconX = centerX + (int) (midRadius * Math.cos(midAngle)) - 8;
            int iconY = centerY + (int) (midRadius * Math.sin(midAngle)) - 8;

            context.drawItem(list.get(i).stack(), iconX, iconY);

            boolean hovered = (i == selectedIndex);
            int textColor = getShulkerTextColor(list.get(i).stack(), hovered);
            int labelCenterX = iconX + 8; // horizontal center of the 16x16 icon
            int labelCenterY = iconY + 20; // just below the icon

            drawScaledLabel(context, list.get(i).stack().getName(), labelCenterX, labelCenterY, textColor);
        }

        context.fill(centerX - 3, centerY - 3, centerX + 3, centerY + 3, 0xFFFFFFFF);
    }

    private int getShulkerTextColor(ItemStack stack, boolean hovered) {
        int rgb = 0xBBBBBB; // fallback for the plain undyed shulker box (no DyeColor)

        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBoxBlock) {
            DyeColor color = shulkerBoxBlock.getColor();
            if (color != null) {
                rgb = color.getEntityColor();
            }
        }

        if (!hovered) {
            // dim slightly when not hovered, same treatment as before
            int r = (int) (((rgb >> 16) & 0xFF) * 0.75f);
            int g = (int) (((rgb >> 8) & 0xFF) * 0.75f);
            int b = (int) ((rgb & 0xFF) * 0.75f);
            rgb = (r << 16) | (g << 8) | b;
        }

        return 0xFF000000 | rgb;
    }

    private static final float LABEL_MAX_SCALE = 0.7f;
    private static final float LABEL_MIN_SCALE = 0.35f; // floor so text never becomes unreadably tiny
    private static final int LABEL_MAX_SCREEN_WIDTH = 60; // px, as actually seen on screen after scaling

    private void drawScaledLabel(DrawContext context, Text fullText, int centerX, int centerY, int color) {
        String full = fullText.getString();
        int unscaledWidth = this.textRenderer.getWidth(full);

        // Start at the max scale, shrink further only if it still wouldn't fit
        float scale = LABEL_MAX_SCALE;
        float scaledWidth = unscaledWidth * scale;
        if (scaledWidth > LABEL_MAX_SCREEN_WIDTH) {
            scale = LABEL_MAX_SCREEN_WIDTH / (float) unscaledWidth;
            scale = Math.max(scale, LABEL_MIN_SCALE);
        }

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(centerX, centerY, 0);
        matrices.scale(scale, scale, 1f);
        context.drawCenteredTextWithShadow(this.textRenderer, fullText, 0, 0, color);
        matrices.pop();
    }

    private void drawWedge(DrawContext context, int centerX, int centerY,
                           int innerRadius, int outerRadius,
                           double startAngle, double endAngle, int color) {

        MatrixStack matrices = context.getMatrices();
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        float a = ((color >> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);

        for (int step = 0; step <= SEGMENTS_PER_WEDGE; step++) {
            double t = startAngle + (endAngle - startAngle) * step / SEGMENTS_PER_WEDGE;

            float outerX = centerX + (float) (outerRadius * Math.cos(t));
            float outerY = centerY + (float) (outerRadius * Math.sin(t));
            float innerX = centerX + (float) (innerRadius * Math.cos(t));
            float innerY = centerY + (float) (innerRadius * Math.sin(t));

            buffer.vertex(matrix, outerX, outerY, 0).color(r, g, b, a);
            buffer.vertex(matrix, innerX, innerY, 0).color(r, g, b, a);
        }

        BufferRenderer.drawWithGlobalProgram(buffer.end());
        RenderSystem.disableBlend();
    }

    private int getWedgeUnderMouse(int mouseX, int mouseY, int centerX, int centerY, int count) {
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double distance = Math.sqrt(dx * dx + dy * dy);

        if (distance < INNER_RADIUS || distance > OUTER_RADIUS + 20) return -1;

        double angle = Math.atan2(dy, dx) + (Math.PI / 2) + (Math.PI / count);
        if (angle < 0) angle += 2 * Math.PI;

        double wedgeSize = (2 * Math.PI) / count;
        return ((int) (angle / wedgeSize)) % count;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (EnderChestPlusClient.getShulkerBoxRadialKeyBinding().matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        super.removed();
        List<ShulkerPayloads.ShulkerEntry> list = entries();
        if (selectedIndex >= 0 && selectedIndex < list.size()) {
            int slotIndex = list.get(selectedIndex).slotIndex();
            ClientPlayNetworking.send(new ShulkerPayloads.OpenShulkerPayload(slotIndex));
        }
    }
}