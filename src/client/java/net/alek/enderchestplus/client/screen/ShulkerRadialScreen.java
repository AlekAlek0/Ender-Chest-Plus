package net.alek.enderchestplus.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.alek.enderchestplus.client.EnderChestPlusClient;
import net.alek.enderchestplus.networking.ShulkerPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.*;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class ShulkerRadialScreen extends Screen {

    private static final int INNER_RADIUS = 28;
    private static final int OUTER_RADIUS = 85;
    private static final int SEGMENTS_PER_WEDGE = 12;

    private int selectedIndex = -1;
    private int previousSelectedIndex = -2; // sentinel distinct from -1 (dead zone) so the first hover always triggers

    public ShulkerRadialScreen() {
        super(Text.literal("Ender Chest Radial"));
    }

    // Visual rainbow order — not DyeColor's declaration order, which isn't spectrum-sorted.
    // The null entry represents the plain undyed shulker box, placed between PURPLE and MAGENTA.
    private static final List<DyeColor> RAINBOW_ORDER = Arrays.asList(
            DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME,
            DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE,
            DyeColor.PURPLE, null, DyeColor.MAGENTA, DyeColor.PINK, DyeColor.WHITE,
            DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK, DyeColor.BROWN
    );

    private List<ShulkerPayloads.ShulkerEntry> entries() {
        List<ShulkerPayloads.ShulkerEntry> raw = EnderChestPlusClient.getCurrentShulkerList();

        List<ShulkerPayloads.ShulkerEntry> sorted = new ArrayList<>(raw);
        sorted.sort(Comparator.comparingInt(e -> RAINBOW_ORDER.indexOf(getShulkerColor(e.stack()))));

        return sorted;
    }

    private DyeColor getShulkerColor(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBoxBlock) {
            return shulkerBoxBlock.getColor();
        }
        return null;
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

        if (selectedIndex != previousSelectedIndex && selectedIndex != -1) {
            assert this.client != null;
            this.client.getSoundManager().play(
                    PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F)
            );
        }
        previousSelectedIndex = selectedIndex;

        for (int i = 0; i < count; i++) {
            double startAngle = (2 * Math.PI * i) / count - (Math.PI / 2) - (Math.PI / count);
            double endAngle = startAngle + (2 * Math.PI / count);

            boolean hovered = (i == selectedIndex);
            int color = hovered ? 0xFF2C3454 : 0x60141527;

            drawWedge(context, centerX, centerY, INNER_RADIUS, OUTER_RADIUS, startAngle, endAngle, color);
        }

        int midRadius = (INNER_RADIUS + OUTER_RADIUS) / 2;
        for (int i = 0; i < count; i++) {
            double midAngle = (2 * Math.PI * i) / count - (Math.PI / 2);
            int iconX = centerX + (int) (midRadius * Math.cos(midAngle)) - 8;
            int iconY = centerY + (int) (midRadius * Math.sin(midAngle)) - 8;

            context.drawItem(list.get(i).stack(), iconX, iconY);
        }

        // Show the name of whichever wedge is currently hovered, above the whole wheel
        if (selectedIndex >= 0 && selectedIndex < count) {
            ItemStack hoveredStack = list.get(selectedIndex).stack();
            int textColor = getShulkerTextColor(hoveredStack);
            int labelY = centerY - OUTER_RADIUS - 24; // above the wheel, with some padding

            drawScaledLabel(context, hoveredStack.getName(), centerX, labelY, textColor);
        }
    }

    private int getShulkerTextColor(ItemStack stack) {
        DyeColor color = getShulkerColor(stack);
        int rgb = (color != null) ? color.getEntityColor() : 0xBBBBBB; // fallback for the plain undyed shulker box

        return 0xFF000000 | rgb;
    }



    private void drawScaledLabel(DrawContext context, Text fullText, int centerX, int centerY, int color) {

        float scale = 1.0f;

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