package dev.kisuny.apothic_spoils.client;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.network.SealedChosenPayload;
import dev.kisuny.apothic_spoils.sealed.SealedChoice;
import dev.kisuny.apothic_spoils.sealed.SealedItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public final class FadedScrollScreen extends Screen {
    private static final int WIDTH = 180;
    private static final int HEIGHT = 198;
    private static final int ROLL = 17;
    private static final int SHEET = HEIGHT - 2 * ROLL;
    private static final int CLOSE_TICKS = 24;

    private final int slot;
    private final ResourceLocation scroll;
    private final List<ItemStack> options;
    private int left;
    private int top;
    private int age;
    private int closeTicks;
    private int chosen = -1;

    private FadedScrollScreen(int slot, ItemStack stack) {
        super(Component.translatable(stack.getDescriptionId() + ".choose"));
        this.slot = slot;
        SealedChoice choice = stack.get(SpoilsRegistry.SEALED_CHOICE);
        this.scroll = ApothicSpoils.locate("textures/gui/faded_scroll_" + choice.kind() + ".png");
        this.options = choice.items();
    }

    public static void open(int slot) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new FadedScrollScreen(slot, minecraft.player.getInventory().getItem(slot)));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 0.85F));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (int i = 0; i < options.size(); i++) addRenderableWidget(new EnchantmentLine(left + 26, top + 59 + i * 41, i));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        age++;
        if (chosen >= 0) {
            if (++closeTicks >= CLOSE_TICKS) onClose();
        } else if (!minecraft.player.getInventory().getItem(slot).has(SpoilsRegistry.SEALED_CHOICE)) onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        float lower = Mth.square(Mth.clampedMap(closeProgress(), 0.78F, 1F, 0F, 1F));
        graphics.pose().pushPose();
        graphics.pose().translate(0F, (SHEET - unrolled()) / 2F + lower * (height + ROLL) / 2F, 0F);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
        if (chosen >= 0) {
            if (closeProgress() < 0.3F) renderRunes(graphics, closeProgress());
            renderBook(graphics, closeProgress());
        } else if (getChildAt(mouseX, mouseY).orElse(null) instanceof EnchantmentLine line) graphics.renderTooltip(font, options.get(line.option), mouseX, mouseY);
    }

    private void renderRunes(GuiGraphics graphics, float progress) {
        RandomSource random = RandomSource.create(slot);
        Style alt = Style.EMPTY.withFont(ResourceLocation.withDefaultNamespace("alt"));
        int nameWidth = Math.min(128, font.width(SealedItem.optionName(options.get(chosen))));
        float gather = Mth.square(Mth.clampedMap(progress, 0F, 0.3F, 0F, 1F));
        int color = ink(FastColor.ARGB32.lerp(gather, 0xFF6F5A3E, 0xFF7A3FC0), Math.min(1F, progress * 12F));
        for (int i = 0; i < 24; i++) {
            Component rune = Component.literal(Character.toString('a' + random.nextInt(26))).withStyle(alt);
            float x = Mth.lerp(gather, random.nextFloat() * 128F, 64F + (random.nextFloat() - 0.5F) * nameWidth);
            float y = Mth.lerp(gather, 59F + random.nextFloat() * 112F, chosenY());
            graphics.drawString(font, rune, left + 26 + (int) x, top + (int) y, color, false);
        }
    }

    private void renderBook(GuiGraphics graphics, float progress) {
        float rise = (float) Mth.smoothstep(Mth.clampedMap(progress, 0.2F, 0.52F, 0F, 1F));
        float fall = Mth.square(Mth.clampedMap(progress, 0.62F, 1F, 0F, 1F));
        float x = Mth.lerp(fall, left + 90F, Inventory.isHotbarSlot(slot) ? width / 2F - 80F + slot * 20F : width / 2F);
        float y = Mth.lerp(fall, top + chosenY() + 24F - rise * 50F, height - 11F);
        float scale = Mth.lerp(fall, 3F, 1F);
        graphics.enableScissor(0, 0, width, rise < 1F ? top + chosenY() : height);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 200F);
        graphics.pose().scale(scale, scale, 1F);
        graphics.renderItem(options.get(chosen), -8, -8);
        graphics.pose().popPose();
        graphics.disableScissor();
    }

    private int chosenY() {
        return 70 + chosen * 41;
    }

    @Override
    public void onClose() {
        if (chosen >= 0) {
            PacketDistributor.sendToServer(new SealedChosenPayload(slot, chosen));
            minecraft.player.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 0.9F);
        }
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int unrolled = unrolled();
        graphics.blit(scroll, left, top, 0F, 0F, WIDTH, ROLL + unrolled, WIDTH, HEIGHT);
        graphics.blit(scroll, left, top + ROLL + unrolled, 0F, HEIGHT - ROLL, WIDTH, ROLL, WIDTH, HEIGHT);
        float written = Mth.clampedMap(ageInTicks(), 6F, 12F, 0F, 1F) * Math.max(0F, 1F - closeProgress() * 2F);
        int y = top + 28;
        for (FormattedCharSequence line : font.split(title, 118)) {
            graphics.drawString(font, line, left + 96 - font.width(line) / 2, y, ink(0x6A4522, written), false);
            y += font.lineHeight;
        }
    }

    private int unrolled() {
        float opened = 1F - Mth.square(Mth.clampedMap(ageInTicks(), 0F, 8F, 1F, 0F));
        float rolled = (float) Mth.smoothstep(Mth.clampedMap(closeProgress(), 0.55F, 0.8F, 0F, 1F));
        return Math.round(SHEET * opened * (1F - rolled));
    }

    private float ageInTicks() {
        return age + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
    }

    private float closeProgress() {
        return chosen < 0 ? 0F : Math.min(1F, (closeTicks + minecraft.getTimer().getGameTimeDeltaPartialTick(false)) / CLOSE_TICKS);
    }

    private static int ink(int color, float alpha) {
        return FastColor.ARGB32.color(Math.max(4, (int) (alpha * 255F)), color);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (chosen >= 0) {
            onClose();
            return true;
        }
        if (age < 30) {
            age = 30;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (!minecraft.options.keyInventory.matches(keyCode, scanCode)) return false;
        onClose();
        return true;
    }

    private final class EnchantmentLine extends AbstractButton {
        private final int option;
        private final FormattedCharSequence runes;
        private float focus;

        private EnchantmentLine(int x, int y, int option) {
            super(x, y, 128, 30, SealedItem.optionName(options.get(option)));
            this.option = option;
            EnchantmentNames.getInstance().initSeed(getMessage().getString().hashCode());
            this.runes = font.split(EnchantmentNames.getInstance().getRandomName(font, width), width).getFirst();
        }

        @Override
        public void onPress() {
            if (chosen < 0) chosen = option;
        }

        @Override
        public void playDownSound(SoundManager sounds) {
            if (chosen < 0) sounds.play(SimpleSoundInstance.forUI(SoundEvents.ENCHANTMENT_TABLE_USE, 0.8F));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            float written = Mth.clampedMap(ageInTicks(), 8F + option * 5F, 20F + option * 5F, 0F, 1F);
            float fade = option == chosen ? Mth.clampedMap(closeProgress(), 0.35F, 0.55F, 1F, 0F) : Math.max(0F, 1F - closeProgress() * 4F);
            focus = Mth.approach(focus, option == chosen || chosen < 0 && isHoveredOrFocused() ? 1F : 0F, 0.2F * partialTick);

            int runeColor = ink(FastColor.ARGB32.lerp(focus, 0xFF6F5A3E, 0xFF7A3FC0), written * fade * (0.55F + 0.45F * focus));
            graphics.drawString(font, runes, getX() + (width - font.width(runes)) / 2, getY(), runeColor, false);
            int letters = (int) (written * getMessage().getString().length());
            int y = getY() + 11;
            for (FormattedText line : font.getSplitter().splitLines(getMessage(), width, Style.EMPTY)) {
                String name = line.getString();
                Component text = Component.literal(name.substring(0, Mth.clamp(letters, 0, name.length()))).withStyle(style -> style.withUnderlined(focus == 1F));
                graphics.drawString(font, text, getX() + (width - font.width(name)) / 2, y, ink(FastColor.ARGB32.lerp(focus, 0xFF5A4329, 0xFF24120A), fade), false);
                letters -= name.length();
                y += font.lineHeight;
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
