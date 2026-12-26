package dev.kisuny.apothic_spoils.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.sealed.SealedGearItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import java.util.List;

@EventBusSubscriber(modid = ApothicSpoils.MOD_ID, value = Dist.CLIENT)
public final class SealedGearRenderer {
    private static ModelResourceLocation model(int rank, boolean open) {
        return ModelResourceLocation.standalone(ApothicSpoils.locate("item/sealed_sack_" + SealedGearItem.RARITIES.get(rank) + (open ? "_open" : "")));
    }

    @SubscribeEvent
    public static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        for (int rank = 0; rank < SealedGearItem.RARITIES.size(); rank++) {
            event.register(model(rank, false));
            event.register(model(rank, true));
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        SealedGearReveal reveal = SealedGearReveal.active;
        if (reveal == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Camera camera = event.getCamera();
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = reveal.age + partialTick;
        float close = reveal.closeTicks == 0 ? 0F : Math.min(1F, (reveal.closeTicks + partialTick) / SealedGearReveal.CLOSE_TICKS);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack poseStack = event.getPoseStack();

        poseStack.pushPose();
        poseStack.translate(-camera.getPosition().x, -camera.getPosition().y, -camera.getPosition().z);
        renderAura(reveal, poseStack, buffers.getBuffer(RenderType.dragonRays()), camera, time);
        buffers.endBatch();
        renderSack(reveal, poseStack, buffers, time, close);
        buffers.endBatch();
        renderBeam(reveal, poseStack, buffers.getBuffer(RenderType.dragonRays()), time, close);
        for (int i = 0; i < reveal.options.size(); i++) renderOption(reveal, i, poseStack, buffers, camera, partialTick, close);
        buffers.endBatch();
        poseStack.popPose();
    }

    private static void renderSack(SealedGearReveal reveal, PoseStack poseStack, MultiBufferSource buffers, float time, float close) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean open = time >= reveal.openTick && close < 0.6F;
        float flight = Math.min(1F, time / SealedGearReveal.LAND_TICK);
        float wobble = reveal.wobble(time) * (8F + 6F * reveal.tension(time));
        float squash = 0.25F * Mth.sin(Mth.clampedMap(time, SealedGearReveal.LAND_TICK, SealedGearReveal.LAND_TICK + 4F, 0F, Mth.PI))
                - 0.2F * Mth.sin(Mth.clampedMap(time, reveal.openTick, reveal.openTick + 5F, 0F, Mth.PI));
        float scale = 0.95F * Mth.lerp(flight, 0.35F, 1F) * Mth.clampedMap(close, 0.6F, 1F, 1F, 0F);
        Vec3 pos = reveal.hand.lerp(reveal.ground, flight).add(0, Mth.sin(flight * Mth.PI) * 0.45, 0);

        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(-reveal.yaw + (1F - flight) * 200F));
        poseStack.mulPose(Axis.XP.rotationDegrees((1F - flight) * 70F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(wobble));
        poseStack.scale(scale, scale * (1F - squash), scale);
        poseStack.translate(0F, 0.5F, 0F);
        int light = LevelRenderer.getLightColor(minecraft.level, BlockPos.containing(pos));
        minecraft.getItemRenderer().render(reveal.sack, ItemDisplayContext.NONE, false, poseStack, buffers, light, OverlayTexture.NO_OVERLAY,
                minecraft.getModelManager().getModel(model(reveal.rank, open)));
        poseStack.popPose();
    }

    private static void renderAura(SealedGearReveal reveal, PoseStack poseStack, VertexConsumer buffer, Camera camera, float time) {
        float strength = reveal.tension(time) * (0.75F + 0.35F * Math.abs(reveal.wobble(time)));
        poseStack.pushPose();
        poseStack.translate(reveal.ground.x, reveal.ground.y + 0.54, reveal.ground.z);
        poseStack.mulPose(camera.rotation());
        poseStack.mulPose(Axis.XP.rotationDegrees(90F));
        float size = 0.45F + 0.45F * strength;
        renderGlow(poseStack, buffer, reveal.color, strength * 0.85F, new Vector3f(size, 0F, 0F), new Vector3f(size, 0F, 0F).rotateY(Mth.PI / 8F));
        poseStack.popPose();
    }

    private static void renderBeam(SealedGearReveal reveal, PoseStack poseStack, VertexConsumer buffer, float time, float close) {
        float glow = Mth.clampedMap(time, reveal.openTick, reveal.openTick + 8F, 0F, 1F) * (1F - close);
        float height = reveal.mythic ? 2.4F : 0.7F + reveal.rank * 0.35F;
        poseStack.pushPose();
        poseStack.translate(reveal.ground.x, reveal.ground.y + 0.54, reveal.ground.z);
        renderGlow(poseStack, buffer, reveal.color, glow * 0.12F,
                new Vector3f(0.17F, 0F, 0F), new Vector3f(0.6F, height, 0F), new Vector3f(0F, height, 0F));
        if (reveal.mythic) {
            renderGlow(poseStack, buffer, 0xFFD9A0, glow * 0.06F,
                    new Vector3f(0.17F, 0F, 0F), new Vector3f(0.25F, 3F, 0F), new Vector3f(0F, 3F, 0F));
        }
        poseStack.popPose();
    }

    private static void renderGlow(PoseStack poseStack, VertexConsumer buffer, int color, float alpha, Vector3f... rim) {
        if (alpha <= 0F) return;
        int bright = FastColor.ARGB32.color((int) (alpha * 255F), color);
        int faded = FastColor.ARGB32.color(0, color);
        for (int side = 0; side < 16; side++) {
            poseStack.mulPose(Axis.YP.rotationDegrees(22.5F));
            PoseStack.Pose pose = poseStack.last();
            for (int i = 1; i < rim.length; i++) {
                buffer.addVertex(pose, 0F, 0F, 0F).setColor(bright);
                buffer.addVertex(pose, rim[i - 1]).setColor(faded);
                buffer.addVertex(pose, rim[i]).setColor(faded);
                buffer.addVertex(pose, 0F, 0F, 0F).setColor(bright);
                buffer.addVertex(pose, rim[i]).setColor(faded);
                buffer.addVertex(pose, rim[i - 1]).setColor(faded);
            }
        }
    }

    private static void renderOption(SealedGearReveal reveal, int index, PoseStack poseStack, MultiBufferSource buffers, Camera camera, float partialTick, float close) {
        SealedGearReveal.Option option = reveal.options.get(index);
        if (reveal.chosen != null && reveal.chosen != option) return;
        Minecraft minecraft = Minecraft.getInstance();
        float time = reveal.age + partialTick;
        float start = reveal.openTick + index;
        float rise = (float) Mth.smoothstep(Mth.clampedMap(time, start, start + 7F, 0F, 1F));
        if (reveal.chosen == null) rise *= Math.max(0F, 1F - close * 2F);
        if (rise == 0F) return;

        float focus = Mth.lerp(partialTick, option.lastFocus, option.focus);
        float scale = rise * 0.6F * (1F + focus * 0.25F);
        Vec3 pos = reveal.ground.add(0, 0.75, 0).lerp(option.pos, rise)
                .add(0, Mth.sin(rise * Mth.PI) * 0.3 + Mth.sin(time * 0.09F + index * 2F) * 0.03, 0)
                .lerp(camera.getPosition(), focus * 0.14);
        if (reveal.chosen == option) {
            float flight = Mth.square(Mth.clampedMap(close, 0.35F, 1F, 0F, 1F));
            pos = pos.add(0, Mth.sin(Math.min(1F, close * 2F) * Mth.HALF_PI) * 0.12, 0).lerp(reveal.handPosition(), flight);
            scale *= 1F - 0.6F * flight;
        }

        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);
        float halo = Math.max(focus, reveal.mythic ? rise * 0.4F : 0F) * (1F - close);
        if (halo > 0F) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180F - camera.getYRot()));
            poseStack.translate(0F, 0F, -0.12F);
            renderRays(poseStack, buffers.getBuffer(RenderType.dragonRays()), 0.6F * halo, reveal.color, 0.5F * halo, time + index * 40F);
            poseStack.popPose();
        }
        if (rise == 1F && close == 0F) {
            Component name = option.stack.getItem().getName(option.stack);
            poseStack.pushPose();
            poseStack.translate(0F, -0.4F, 0F);
            poseStack.mulPose(camera.rotation());
            poseStack.scale(0.0085F, -0.0085F, 0.0085F);
            minecraft.font.drawInBatch(name, -minecraft.font.width(name) / 2F, 0F, 0xE8E0EA, true, poseStack.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            poseStack.popPose();
        }
        poseStack.mulPose(Axis.YP.rotationDegrees((1F - rise) * 540F - camera.getYRot()));
        poseStack.scale(scale, scale, scale);
        int light = light(minecraft.level, pos, 7 + (int) (focus * 8F));
        minecraft.getItemRenderer().renderStatic(option.stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, minecraft.level, 0);
        poseStack.popPose();
    }

    private static void renderRays(PoseStack poseStack, VertexConsumer buffer, float length, int color, float alpha, float time) {
        RandomSource random = RandomSource.create(432L);
        int edge = FastColor.ARGB32.color(0, color);
        for (int i = 0; i < 16; i++) {
            float height = length * Mth.nextFloat(random, 0.6F, 1F);
            float width = height * Mth.nextFloat(random, 0.06F, 0.14F);
            int center = FastColor.ARGB32.color((int) (alpha * (0.75F + 0.25F * Mth.sin(time * 0.1F + i * 2F)) * 255F), color);
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotation((i + random.nextFloat()) / 16F * Mth.TWO_PI));
            PoseStack.Pose pose = poseStack.last();
            buffer.addVertex(pose, 0F, 0F, 0F).setColor(center);
            buffer.addVertex(pose, width, height, 0F).setColor(edge);
            buffer.addVertex(pose, -width, height, 0F).setColor(edge);
            poseStack.popPose();
        }
    }

    private static int light(Level level, Vec3 pos, int glow) {
        BlockPos blockPos = BlockPos.containing(pos);
        return LightTexture.pack(Math.max(glow, level.getBrightness(LightLayer.BLOCK, blockPos)), level.getBrightness(LightLayer.SKY, blockPos));
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        SealedGearReveal reveal = SealedGearReveal.active;
        if (reveal == null || reveal.burstTicks == 0) return;
        float shake = burst(reveal, (float) event.getPartialTick()) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        event.setRoll(event.getRoll() + Mth.sin(shake * 12F) * shake);
    }

    @SubscribeEvent
    public static void onRenderShade(RenderGuiEvent.Pre event) {
        SealedGearReveal reveal = SealedGearReveal.active;
        if (reveal == null || reveal.closeTicks > 0) return;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        fillScreen(event.getGuiGraphics(), 0x080204, reveal.tension(reveal.age + partialTick) * 0.4F);
        fillScreen(event.getGuiGraphics(), 0xFFC27A, burst(reveal, partialTick) * 0.2F);
    }

    private static float burst(SealedGearReveal reveal, float partialTick) {
        return Math.max(0F, reveal.burstTicks - partialTick) / SealedGearReveal.BURST_TICKS;
    }

    private static void fillScreen(GuiGraphics graphics, int color, float alpha) {
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), FastColor.ARGB32.color((int) (alpha * 255F), color));
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        SealedGearReveal reveal = SealedGearReveal.active;
        Minecraft minecraft = Minecraft.getInstance();
        if (reveal == null || reveal.hovered == null || minecraft.screen != null) return;
        GuiGraphics graphics = event.getGuiGraphics();
        ItemStack stack = reveal.hovered.stack;
        List<Component> lines = Screen.getTooltipFromItem(minecraft, stack);
        int width = lines.stream().mapToInt(minecraft.font::width).max().orElse(0) + 12;
        int height = lines.size() * 10 + 8;
        float left = graphics.guiWidth() / 2F + graphics.guiHeight() * 0.4F;
        float scale = Math.min(Mth.clamp((graphics.guiWidth() - left - 4F) / width, 0.75F, 1F), (graphics.guiHeight() - 8F) / height);
        left = Math.min(left, graphics.guiWidth() - 4F - width * scale);
        graphics.pose().pushPose();
        graphics.pose().translate(left, (graphics.guiHeight() - height * scale) / 2F, 0F);
        graphics.pose().scale(scale, scale, 1F);
        graphics.renderTooltip(minecraft.font, stack, -6, 12);
        graphics.pose().popPose();
    }
}
