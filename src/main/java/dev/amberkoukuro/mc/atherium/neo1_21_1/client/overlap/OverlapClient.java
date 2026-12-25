package dev.amberkoukuro.mc.atherium.neo1_21_1.client.overlap;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ManaHud;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.ui.Trim;
import dev.amberkoukuro.mc.atherium.neo1_21_1.overlap.MatrixOverlap;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class OverlapClient extends ClientKit {
    public static final OverlapClient KIT = new OverlapClient();
    private static final int CYAN = 0x58F0E0, MAGENTA = 0xF050C0;

    private CameraType cameraBefore;
    private int cursor;
    private boolean sneaked;

    private OverlapClient() {
        super(MatrixOverlap.KIT);
        NeoForge.EVENT_BUS.addListener(this::scroll);
    }

    private static boolean holds(LocalPlayer player) {
        return player.getMainHandItem().is(ModItems.stack("overlap_lens").getItem());
    }

    private static void bracket(GuiGraphics graphics, int x, int y, int half, int arm, int colour) {
        int hh = Math.min(half, 11);
        for (int sx : new int[]{-1, 1}) {
            for (int sy : new int[]{-1, 1}) {
                int px = x + sx * half, py = y + sy * hh;
                graphics.fill(Math.min(px, px - sx * arm), py, Math.max(px, px - sx * arm) + 1, py + 1, colour);
                graphics.fill(px, Math.min(py, py - sy * arm), px + 1, Math.max(py, py - sy * arm) + 1, colour);
            }
        }
    }

    private static Entity seen(LocalPlayer player, float partial) {
        Vec3 eye = player.getEyePosition(partial), end = eye.add(player.getViewVector(partial)
                .scale(MatrixOverlap.RANGE));
        var hit = ProjectileUtil.getEntityHitResult(player, eye, end,
                new AABB(eye, end).inflate(1),
                e -> e instanceof LivingEntity && e.isPickable() && !e.isSpectator(),
                MatrixOverlap.RANGE * MatrixOverlap.RANGE);
        return hit == null ? null : hit.getEntity();
    }

    private static void lock(Canvas canvas, Entity target, float partial, float time, int rgb, float alpha) {
        Vec3 at = target.getPosition(partial).add(0, target.getBbHeight() / 2, 0);
        Vec3 to = canvas.eye().subtract(at).normalize();
        Vec3 right = to.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(to).normalize();
        double size = Math.max(target.getBbWidth(), target.getBbHeight()) * 0.65 + 0.2;
        double arm = size * 0.45, turn = time * 0.06;
        float width = (float) (0.03 + canvas.eye().distanceTo(at) * 0.002);
        int colour = Canvas.colour(rgb, alpha);
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            Vec3 out = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            Vec3 side = right.scale(-Math.sin(a)).add(up.scale(Math.cos(a)));
            Vec3 corner = at.add(out.scale(size)).add(side.scale(size * 0.4));
            canvas.beam(corner, corner.subtract(side.scale(arm)), width * 2, colour);
            canvas.beam(corner, corner.subtract(out.scale(arm * 0.6)), width * 2, colour);
        }
        canvas.hoop(at, to, (float) size * 1.25F, width, (float) -turn, 0, rgb, alpha * 0.5F);
    }

    private int phase() {
        return status(0);
    }

    private boolean active() {
        return phase() != MatrixOverlap.NONE;
    }

    @Override
    public boolean commanding(LocalPlayer player) {
        return active() && holds(player);
    }

    @Override
    public void attack(boolean held) {
        send(phase() == MatrixOverlap.CHOOSING ? MatrixOverlap.PICK + cursor : 0);
    }

    @Override
    public void ability(int index) {
    }

    private void scroll(InputEvent.MouseScrollingEvent event) {
        if (active() && Minecraft.getInstance().screen == null) {
            event.setCanceled(true);
            if (phase() == MatrixOverlap.CHOOSING && event.getScrollDeltaY() != 0) {
                cursor = Math.floorMod(cursor - (int) Math.signum(event.getScrollDeltaY()), Residue.values().length);
            }
        }
    }

    @Override
    public void tick(Minecraft mc) {
        if (active() && mc.player != null) {
            if (cameraBefore == null) {
                cameraBefore = mc.options.getCameraType();
                cursor = 0;
            }
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            boolean sneak = mc.options.keyShift.isDown();
            if (sneak && !sneaked) {
                send(MatrixOverlap.CANCEL);
            }
            sneaked = sneak;
        } else if (cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }

    @Override
    public void clear() {
        if (cameraBefore != null) {
            Minecraft.getInstance().options.setCameraType(cameraBefore);
            cameraBefore = null;
        }
    }

    @Override
    public boolean showsBar(LocalPlayer player) {
        return holds(player);
    }

    @Override
    public Component keyLabel(int ability) {
        return Component.empty();
    }

    @Override
    public void hud(GuiGraphics graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!active()) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float time = SpellClock.time(partial);
        graphics.fill(0, 0, w, h, 0x20103848);
        for (int y = (int) (time % 4); y < h; y += 4) {
            graphics.fill(0, y, w, y + 1, 0x1438F0E0);
        }
        int sweep = (int) (time * 3 % (h + 40)) - 20;
        graphics.fillGradient(0, sweep - 14, w, sweep, 0x0058F0E0, 0x3058F0E0);
        graphics.fillGradient(0, 0, w, h / 5, 0xC0040814, 0x00040814);
        graphics.fillGradient(0, h * 4 / 5, w, h, 0x00040814, 0xC0040814);
        bracket(graphics, w / 2, h / 2, phase() == MatrixOverlap.MARKING ? 16 : 10, 5, 0xFF000000 | CYAN);
        int title = Math.max(8, Trim.takeBottom() + 5), list = Math.max(34, ManaHud.bottom() + 6);
        graphics.drawCenteredString(mc.font, Component.translatable("ability.atherium.matrix_overlap"), w / 2, title,
                CYAN);
        float left = Math.max(0, status(2) - sinceStatus(partial));
        int bar = (int) (100 * left / MatrixOverlap.TIME);
        graphics.fill(w / 2 - 50, title + 12, w / 2 + 50, title + 14, 0x60FFFFFF);
        graphics.fill(w / 2 - 50, title + 12, w / 2 - 50 + bar, title + 14, 0xFF000000 | CYAN);
        for (int i = 0; i < MatrixOverlap.TARGETS; i++) {
            Entity target = mc.level.getEntity(status(3 + i));
            int y = list + i * 14;
            graphics.fill(8, y - 2, 150, y + 10, 0x80061420);
            graphics.fill(8, y - 2, 10, y + 10, 0xFF000000 | (target == null ? 0x405060 : MAGENTA));
            graphics.drawString(mc.font, target == null ? Component.literal("- - -")
                            : Component.literal(target.getName().getString() + "  "
                            + Math.round(target.distanceTo(mc.player)) + "m"), 14, y,
                    target == null ? 0x607080 : 0xF0FFFF);
        }
        if (phase() == MatrixOverlap.CHOOSING) {
            wheel(graphics, w, h);
        }
        graphics.drawCenteredString(mc.font, Component.translatable(phase() == MatrixOverlap.MARKING
                ? "hud.atherium.overlap.mark" : "hud.atherium.overlap.choose"), w / 2, h - 60, 0xD8FFFA);
    }

    private void wheel(GuiGraphics graphics, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Residue[] all = Residue.values();
        int cx = w / 2 + 40, cy = h / 2 - all.length * 10;
        for (int i = 0; i < all.length; i++) {
            boolean at = i == cursor, chosen = (status(1) & 1 << i) != 0;
            int x = cx + (at ? 10 : 0) + Math.abs(i * 2 - all.length + 1) * -2, y = cy + i * 20;
            graphics.fill(x, y, x + 112, y + 18, chosen ? 0xD0502048 : at ? 0xD0103C48 : 0x90061420);
            graphics.fill(x, y, x + 2, y + 18, 0xFF000000 | all[i].color);
            if (at) {
                bracket(graphics, x + 56, y + 9, 60, 3, 0xFF000000 | CYAN);
            }
            graphics.blit(Atherium.id("textures/mob_effect/" + all[i].id() + ".png"), x + 6, y + 1, 16, 16, 0, 0,
                    18, 18, 18, 18);
            graphics.drawString(mc.font, Component.translatable("effect.atherium." + all[i].id()), x + 26, y + 5,
                    chosen ? 0xFFB0E8 : at ? 0xE8FFFF : 0xA0C0C8);
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.player == null) {
            return;
        }
        for (int i = 0; i < MatrixOverlap.TARGETS; i++) {
            Entity target = mc.level.getEntity(status(3 + i));
            if (target != null) {
                lock(canvas, target, partial, time, MAGENTA, 1);
            }
        }
        if (phase() == MatrixOverlap.MARKING && mc.hitResult instanceof EntityHitResult hit) {
            lock(canvas, hit.getEntity(), partial, time, CYAN, 0.6F);
        } else if (phase() == MatrixOverlap.MARKING) {
            Entity seen = seen(mc.player, partial);
            if (seen != null) {
                lock(canvas, seen, partial, time, CYAN, 0.6F);
            }
        }
    }

    @Override
    public void cue(Cue cue) {
        if (cue.name().equals(MatrixOverlap.FIRE_CUE)) {
            effects.add(new Strike(cue));
            ScreenFx.flash(cue.origin(), CYAN, 0.25F);
        }
    }

    private static final class Strike implements Effect {
        private final Cue cue;
        private final float start = SpellClock.now();

        Strike(Cue cue) {
            this.cue = cue;
        }

        private static int[] colours(int picks) {
            int[] colours = {CYAN, MAGENTA};
            int n = 0;
            for (Residue residue : Residue.values()) {
                if ((picks & 1 << residue.ordinal()) != 0 && n < 2) {
                    colours[n++] = residue == Residue.ENTROPY ? 0x8060E0 : residue.color;
                }
            }
            return colours;
        }

        @Override
        public boolean finished(float time) {
            return time - start > 40;
        }

        @Override
        public void tick(ClientLevel level, float time) {
            if ((int) (time - start) == 8) {
                for (Vec3 at : cue.points()) {
                    ScreenFx.shake(at, 0.5F);
                }
            }
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
            float age = time - start;
            int[] colours = colours(cue.value());
            for (int i = 0; i < cue.points().size(); i++) {
                Vec3 at = ClientKit.tracked(cue.entity(i), cue.point(i), partial);
                float reach = Math.min(1, age / 8), fade = 1 - Math.max(0, age - 14) / 26;
                for (int k = 0; k < 2; k++) {
                    Vec3 side = new Vec3(k == 0 ? 0.35 : -0.35, -0.25, 0);
                    Vec3 from = cue.origin().add(side);
                    canvas.beam(from, from.lerp(at, reach), 0.12F * fade + 0.02F, Canvas.colour(colours[k], fade));
                    if (age > 6) {
                        float close = Math.min(1, (age - 6) / 8);
                        canvas.hoop(at, new Vec3(k == 0 ? 1 : -1, 1, 0.4), 2.6F - 1.8F * close, 0.28F,
                                time * (k == 0 ? 0.3F : -0.3F), 0, colours[k], fade);
                    }
                }
                if (age > 12) {
                    canvas.sprite(at, 3 * fade, Canvas.colour(0xFFFFFF, 0.7F * fade));
                }
            }
        }
    }
}
