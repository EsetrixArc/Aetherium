package dev.amberkoukuro.mc.atherium.neo1_21_1.client.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Rpg;
import dev.amberkoukuro.mc.atherium.neo1_21_1.divine.Divinity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.divine.Relic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DivineClient extends ClientKit {
    public static final DivineClient KIT = new DivineClient();
    private static final double SENSE = 24;

    private final List<BlockPos> treasure = new ArrayList<>();
    private final Matrix4f view = new Matrix4f();
    private Vec3 eye = Vec3.ZERO;

    private DivineClient() {
        super(Divinity.KIT);
    }

    public static void matrices(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            KIT.view.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
            KIT.eye = event.getCamera().getPosition();
        }
    }

    private static Component time(float ticks) {
        int seconds = (int) Math.ceil(ticks / 20);
        return Component.literal(seconds < 60 ? seconds + "s"
                : String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60));
    }

    public static void tooltip(ItemTooltipEvent event) {
        Relic relic = Relic.of(event.getItemStack());
        if (relic == null) {
            return;
        }
        var font = Minecraft.getInstance().font;
        String key = "divine.atherium." + relic.item;
        List<Component> lines = event.getToolTip();
        boolean telling = Screen.hasShiftDown();
        for (String part : new String[]{"dominion", "miracle", "defiance"}) {
            lines.add(Component.translatable("tooltip.atherium.divine." + part,
                    Component.translatable(key + "." + part)).withColor(relic.colour));
            if (telling) {
                for (FormattedText line : font.getSplitter().splitLines(
                        Component.translatable(key + "." + part + ".desc"), 200, Style.EMPTY)) {
                    lines.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY));
                }
            }
        }
        if (!telling) {
            lines.add(Component.translatable("tooltip.atherium.divine.shift").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public Relic held() {
        int at = status(0) - 1;
        return at >= 0 && at < Relic.values().length ? Relic.values()[at] : null;
    }

    @Override
    public void cue(Cue cue) {
        switch (cue.name()) {
            case Divinity.CUT -> play(7, DivineEffects.cut(cue));
            case Divinity.BROKEN -> play(24, DivineEffects.broken(cue));
            case Divinity.REFORGED -> play(20, DivineEffects.reforged(cue));
            case Divinity.PART -> play(34, DivineEffects.part(cue));
            case Divinity.ECLIPSE -> play(40, DivineEffects.eclipse(cue));
            case Divinity.TURN -> play(cue.duration() + 20, DivineEffects.turn(cue));
            case Divinity.NOVA -> play(28, DivineEffects.nova(cue));
            case Divinity.SUN -> play(cue.duration(), DivineEffects.sun(cue));
            case Divinity.THREAD -> play(18, DivineEffects.thread(cue));
            case Divinity.LINK -> play(cue.duration(), DivineEffects.link(cue));
            case Divinity.REWIND -> play(24, DivineEffects.rewind(cue));
            case Divinity.AGE -> play(34, DivineEffects.age(cue));
            case Divinity.SWALLOW -> play(24, DivineEffects.swallow(cue));
            case Divinity.HANDS -> play(cue.duration(), DivineEffects.hands(cue));
            case Divinity.STROKES -> play(cue.duration(), DivineEffects.strokes(cue));
            case Divinity.SETTLE -> play(16, DivineEffects.settle(cue));
            case Divinity.GLINT -> play(8, DivineEffects.glint(cue));
            case Divinity.SHARDS -> play(26, DivineEffects.shatter(cue));
            case Divinity.EXCHANGE -> play(18, DivineEffects.exchange(cue));
            case Divinity.PILLAR -> play(50, DivineEffects.pillar(cue));
            case Divinity.ROAD -> play(32, DivineEffects.road(cue));
            case Divinity.ASIDE -> play(10, DivineEffects.aside(cue));
            case Divinity.DEATH_CARD -> play(45, DivineEffects.deathCard(cue));
            case Divinity.MORPH -> play(18, DivineEffects.morph(cue));
            default -> {
            }
        }
    }

    private void play(float lasts, DivineEffects.Drawn drawn) {
        float born = SpellClock.now();
        effects.add(new Effect() {
            @Override
            public boolean finished(float time) {
                return time - born >= lasts;
            }

            @Override
            public void draw(Canvas canvas, float time, float partial) {
                float age = Math.max(0, time - born);
                drawn.draw(canvas, age, Math.min(1, age / lasts), partial);
            }
        });
    }

    @Override
    public void tick(Minecraft mc) {
        if (held() != Relic.SEXTANT || mc.level == null || mc.player == null) {
            treasure.clear();
            return;
        }
        if (mc.player.tickCount % 20 != 0) {
            return;
        }
        treasure.clear();
        BlockPos middle = mc.player.blockPosition();
        int reach = (int) (SENSE / 16) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                var chunk = mc.level.getChunk((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z);
                chunk.getBlockEntities().forEach((pos, entity) -> {
                    if (pos.distSqr(middle) < SENSE * SENSE && (entity instanceof ChestBlockEntity
                            || entity instanceof BarrelBlockEntity || entity instanceof ShulkerBoxBlockEntity
                            || entity instanceof SpawnerBlockEntity)) {
                        treasure.add(pos.immutable());
                    }
                });
            }
        }
    }

    private void mark(GuiGraphics graphics, Vec3 at, int colour) {
        Vec3 from = at.subtract(eye);
        Vector4f p = view.transform(new Vector4f((float) from.x, (float) from.y, (float) from.z, 1));
        if (p.w <= 0.1F) {
            return;
        }
        int x = Math.round((p.x / p.w * 0.5F + 0.5F) * graphics.guiWidth());
        int y = Math.round((0.5F - p.y / p.w * 0.5F) * graphics.guiHeight());
        if (x < 0 || y < 0 || x >= graphics.guiWidth() || y >= graphics.guiHeight()) {
            return;
        }
        graphics.fill(x - 3, y, x + 4, y + 1, 0x90000000 | colour);
        graphics.fill(x, y - 3, x + 1, y + 4, 0x90000000 | colour);
        graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFF000000 | colour);
        graphics.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        Relic relic = held();
        if (relic == null || mc.options.hideGui || Cutscene.filming() || mc.level == null) {
            return;
        }
        if (relic == Relic.SEXTANT) {
            for (BlockPos pos : treasure) {
                mark(graphics, Vec3.atCenterOf(pos), 0xFFD060);
            }
            for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class,
                    mc.player.getBoundingBox().inflate(SENSE), e -> e instanceof Enemy && e.isAlive())) {
                mark(graphics, e.getPosition(partial).add(0, e.getBbHeight() + 0.3, 0), 0xFF5060);
            }
        }
        plate(graphics, mc, relic, partial);
    }

    private void plate(GuiGraphics graphics, Minecraft mc, Relic relic, float partial) {
        var font = mc.font;
        String key = "divine.atherium." + relic.item;
        Component title = ModItems.stack(relic.item).getHoverName();
        Component[] names = {Component.translatable(key + ".miracle"), Component.translatable(key + ".defiance")};
        Component[] states = new Component[2];
        float[] left = new float[2];
        for (int i = 0; i < 2; i++) {
            left[i] = cooldownLeft(relic.ordinal() * 2 + i, partial);
            states[i] = left[i] > 0 ? time(left[i])
                    : Component.translatable("hud.atherium.divine." + (i == 0 ? "sneak_use" : "ready"));
        }
        Component extra = null;
        if (relic == Relic.NINEFOLD) {
            extra = Component.translatable("hud.atherium.divine.swords", status(1));
        } else if (relic == Relic.HOUR) {
            float undying = status(2) - sinceStatus(partial);
            extra = status(2) > 0 && undying > 0
                    ? Component.translatable("hud.atherium.divine.undying", (int) Math.ceil(undying / 20))
                    : status(1) > 0 ? Component.translatable("hud.atherium.divine.owed",
                    String.format(Locale.ROOT, "%.1f", status(1) / 10F)) : null;
        }
        int wide = font.width(title);
        for (int i = 0; i < 2; i++) {
            wide = Math.max(wide, font.width(names[i]) + font.width(states[i]) + 18);
        }
        if (extra != null) {
            wide = Math.max(wide, font.width(extra));
        }
        int rows = extra == null ? 3 : 4;
        int x = graphics.guiWidth() - wide - 10, y = graphics.guiHeight() * 3 / 10;
        Rpg.plate(graphics, x - 6, y - 5, wide + 12, rows * 11 + 8);
        graphics.drawString(font, title, x, y, 0xFF000000 | relic.colour);
        graphics.fill(x, y + 9, x + wide, y + 10, 0x80000000 | relic.colour);
        for (int i = 0; i < 2; i++) {
            int row = y + 13 + i * 11;
            int gem = left[i] > 0 ? 0xFF5A5048 : 0xFF000000 | relic.colour;
            graphics.fill(x + 2, row + 1, x + 3, row + 6, gem);
            graphics.fill(x, row + 3, x + 5, row + 4, gem);
            graphics.fill(x + 1, row + 2, x + 4, row + 5, gem);
            graphics.drawString(font, names[i], x + 9, row, left[i] > 0 ? Rpg.DIM : Rpg.CREAM);
            graphics.drawString(font, states[i], x + wide - font.width(states[i]), row,
                    left[i] > 0 ? Rpg.DIM : Rpg.GOLD);
        }
        if (extra != null) {
            graphics.drawString(font, extra, x, y + 35, Rpg.GOLD);
        }
    }
}
