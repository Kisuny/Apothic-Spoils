package dev.kisuny.apothic_spoils.client;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.network.SealedChosenPayload;
import dev.kisuny.apothic_spoils.sealed.SealedGearItem;
import dev.kisuny.apothic_spoils.sealed.SealedItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = ApothicSpoils.MOD_ID, value = Dist.CLIENT)
public final class SealedGearReveal {
    static final int LAND_TICK = 7;
    static final int CLOSE_TICKS = 13;
    static final int BURST_TICKS = 8;

    @Nullable
    static SealedGearReveal active;

    final ItemStack sack;
    final int color;
    final int rank;
    final boolean mythic;
    final int openTick;
    final Vec3 hand;
    final Vec3 ground;
    final float yaw;
    final List<Option> options = new ArrayList<>();
    int age;
    int burstTicks;
    int closeTicks;
    @Nullable
    Option hovered;
    @Nullable
    Option chosen;

    private final LocalPlayer player;
    private final ClientLevel level;
    private final int slot;
    private final ParticleOptions sparkle;
    private boolean sneaking;
    private boolean released;

    private SealedGearReveal(LocalPlayer player, int slot) {
        this.player = player;
        this.level = player.clientLevel;
        this.slot = slot;
        this.sack = player.getInventory().getItem(slot).copy();
        this.color = ((SealedItem) sack.getItem()).color(sack);
        this.rank = SealedGearItem.rank(sack);
        this.mythic = rank == 3;
        this.sparkle = mythic ? ParticleTypes.SMALL_FLAME : rank == 2 ? ParticleTypes.REVERSE_PORTAL : new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 0.6F);
        this.openTick = LAND_TICK + (mythic ? 32 : 3);
        this.yaw = player.getDirection().toYRot();
        this.sneaking = player.isShiftKeyDown();

        Vec3 eye = player.getEyePosition();
        this.hand = handPosition();
        Vec3 ahead = BlockPos.containing(clip(eye, player.getYRot(), 2.3)).getCenter();
        this.ground = level.clip(new ClipContext(ahead, ahead.subtract(0, 4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        float aim = (float) Mth.atan2(eye.x - ground.x, ground.z - eye.z) * Mth.RAD_TO_DEG;
        List<ItemStack> items = sack.get(SpoilsRegistry.SEALED_CHOICE).items();
        for (int i = 0; i < items.size(); i++) {
            Vec3 pos = clip(eye, aim + (i - 1) * 24F, 2.2).subtract(0, 0.25, 0);
            double size = pos.distanceTo(eye) * 0.36;
            options.add(new Option(items.get(i), pos, AABB.ofSize(pos, size, size, size)));
        }
    }

    private Vec3 clip(Vec3 eye, float yaw, double distance) {
        Vec3 direction = Vec3.directionFromRotation(0F, yaw);
        HitResult hit = level.clip(new ClipContext(eye, eye.add(direction.scale(distance + 0.4)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return eye.add(direction.scale(Math.max(0.8, hit.getLocation().distanceTo(eye) - 0.4)));
    }

    Vec3 handPosition() {
        return player.getEyePosition().add(Vec3.directionFromRotation(player.getXRot() + 25F, player.getYRot() + 25F).scale(0.7));
    }

    private boolean hasSack() {
        return ItemStack.isSameItemSameComponents(player.getInventory().getItem(slot), sack);
    }

    public static void open(int slot) {
        active = new SealedGearReveal(Minecraft.getInstance().player, slot);
        active.player.displayClientMessage(Component.translatable(active.sack.getDescriptionId() + ".choose"), true);
        active.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F, 0.7F);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (active == null || minecraft.isPaused()) return;
        if (minecraft.player == active.player && active.closeTicks < CLOSE_TICKS) active.tick();
        else active = null;
    }

    private void tick() {
        age++;
        released |= !Minecraft.getInstance().options.keyUse.isDown();
        burstTicks = Math.max(0, burstTicks - 1);
        for (Option option : options) {
            option.lastFocus = option.focus;
            option.focus = Mth.approach(option.focus, option == hovered || option == chosen ? 1F : 0F, 0.25F);
        }
        if (closeTicks > 0) {
            closeTicks++;
            if (chosen != null && closeTicks == CLOSE_TICKS && hasSack()) receive();
            return;
        }

        if (age == LAND_TICK) {
            playSound(SoundEvents.WOOL_FALL, 1F, mythic ? 0.5F : 0.7F);
            BlockPos floor = BlockPos.containing(ground.subtract(0, 0.2, 0));
            spawnParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(floor)), mythic ? 24 : 12, 0.1, 0.05);
        }
        if (mythic && age == LAND_TICK + 5) playSound(SoundEvents.BELL_RESONATE, 0.8F, 0.6F);
        if (age < openTick && age >= LAND_TICK + 5 && (age - LAND_TICK - 5) % 9 == 0) playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F, 0.5F + age * 0.01F);
        if (age == openTick) {
            playSound(SoundEvents.BUNDLE_DROP_CONTENTS, 1F, 0.8F);
            if (mythic) {
                burstTicks = BURST_TICKS;
                playSound(SoundEvents.BELL_BLOCK, 1F, 0.55F);
                spawnParticles(ParticleTypes.SMALL_FLAME, 40, 0.1, 0.12);
            }
        }
        if (age > openTick && age % 4 == 0) spawnParticles(sparkle, 1, 0.8, 0.03);

        if (ready()) {
            hovered = findHovered();
            showHint();
        }
        sneaking &= player.isShiftKeyDown();
        if (player.isShiftKeyDown() && !sneaking || player.distanceToSqr(ground) > 25 || !hasSack()) close(SoundEvents.BUNDLE_INSERT);
    }

    @Nullable
    private Option findHovered() {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getViewVector(1F).scale(4));
        return options.stream().filter(option -> option.box.clip(eye, reach).isPresent()).findFirst().orElse(null);
    }

    private void showHint() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setOverlayMessage(hovered == null
                ? Component.translatable("apothic_spoils.later", minecraft.options.keyShift.getTranslatedKeyMessage())
                : Component.translatable("apothic_spoils.take", minecraft.options.keyUse.getTranslatedKeyMessage()), false);
    }

    float tension(float time) {
        return mythic && time < openTick ? Mth.clampedMap(time, LAND_TICK + 3F, openTick, 0F, 1F) : 0F;
    }

    float wobble(float time) {
        float beat = time - LAND_TICK - 5F;
        if (beat < 0F || time >= openTick) return 0F;
        float phase = Math.min(1F, beat % 9F / 6F);
        return Mth.sin(phase * Mth.TWO_PI) * (1F - phase);
    }

    boolean ready() {
        return age >= openTick + 9 && closeTicks == 0;
    }

    private void click() {
        released = false;
        if (chosen != null) closeTicks = CLOSE_TICKS - 1;
        else if (hovered != null) choose(hovered);
        else if (ready()) close(SoundEvents.BUNDLE_INSERT);
        else if (age < openTick) age = openTick - 1;
    }

    private void close(SoundEvent sound) {
        closeTicks = 1;
        hovered = null;
        Minecraft.getInstance().gui.setOverlayMessage(Component.empty(), false);
        playSound(sound, 1F, 0.9F);
    }

    private void choose(Option option) {
        chosen = option;
        close(SoundEvents.BUNDLE_REMOVE_ONE);
        playSound(SoundEvents.SAND_BREAK, 0.7F, 0.8F);
        for (Option other : options) {
            if (other == option) continue;
            ParticleOptions crumbs = new ItemParticleOption(ParticleTypes.ITEM, other.stack);
            for (int i = 0; i < 18; i++) {
                Vec3 pos = other.pos.offsetRandom(level.random, 0.5F);
                level.addParticle(crumbs, pos.x, pos.y, pos.z, 0, 0.02, 0);
            }
        }
    }

    private void receive() {
        PacketDistributor.sendToServer(new SealedChosenPayload(slot, options.indexOf(chosen)));
        player.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 0.9F);
        player.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1F, 1F);
        if (mythic) {
            burstTicks = BURST_TICKS / 2;
            player.playSound(SoundEvents.BELL_RESONATE, 0.8F, 1.2F);
        }
    }

    private void spawnParticles(ParticleOptions particle, int count, double height, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 motion = new Vec3(level.random.nextGaussian(), 0, level.random.nextGaussian()).normalize().scale(speed);
            level.addParticle(particle, ground.x + motion.x * 2, ground.y + height, ground.z + motion.z * 2, motion.x, 0.03, motion.z);
        }
    }

    private void playSound(SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(ground.x, ground.y, ground.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (active == null || !event.isUseItem() || active.closeTicks > 0 && active.chosen == null) return;
        if (active.hovered == null && active.chosen == null && !active.player.getItemInHand(event.getHand()).is(active.sack.getItem())) return;
        if (active.released) active.click();
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    static final class Option {
        final ItemStack stack;
        final Vec3 pos;
        final AABB box;
        float focus;
        float lastFocus;

        private Option(ItemStack stack, Vec3 pos, AABB box) {
            this.stack = stack;
            this.pos = pos;
            this.box = box;
        }
    }
}
