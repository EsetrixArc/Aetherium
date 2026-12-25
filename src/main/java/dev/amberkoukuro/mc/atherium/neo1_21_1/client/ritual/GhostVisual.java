package dev.amberkoukuro.mc.atherium.neo1_21_1.client.ritual;

import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Effect;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.SpellClock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Circle;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class GhostVisual implements Effect {
    static final Effect NONE = new Effect() {
        @Override
        public boolean finished(float time) {
            return true;
        }

        @Override
        public void draw(Canvas canvas, float time, float partial) {
        }
    };
    private final List<Mark> marks = new ArrayList<>();
    private final float start = SpellClock.now();
    private final int duration;

    GhostVisual(Cue cue) {
        duration = cue.duration();
        for (int i = 0; i < cue.points().size(); i++) {
            marks.add(new Mark(BlockPos.containing(cue.point(i).add(0, 0.5, 0)), Circle.Part.values()[cue.entity(i)]));
        }
    }

    private static boolean chalked(ClientLevel level, BlockPos spot) {
        for (int y = -1; y <= 1; y++) {
            BlockState state = level.getBlockState(spot.above(y));
            if (state.getBlock() instanceof ChalkBlock || state.getBlock() instanceof PedestalBlock
                    || state.getBlock() instanceof PillarBlock) {
                return true;
            }
        }
        return false;
    }

    private static void slab(Canvas canvas, Vec3 foot, double half, double height, int rgb, int deep, float alpha) {
        Vec3[] low = {foot.add(-half, 0, -half), foot.add(half, 0, -half), foot.add(half, 0, half),
                foot.add(-half, 0, half)};
        int face = Canvas.colour(deep, alpha * 0.28F), edge = Canvas.colour(rgb, alpha);
        Vec3 up = new Vec3(0, height, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 a = low[i], b = low[(i + 1) % 4];
            canvas.veil(a, a.add(up), b.add(up), b, face, face, face, face);
            canvas.beam(a, b, 0.05F, edge);
            canvas.beam(a.add(up), b.add(up), 0.05F, edge);
            canvas.beam(a, a.add(up), 0.05F, edge);
        }
        canvas.veil(low[0].add(up), low[1].add(up), low[2].add(up), low[3].add(up), face, face, face, face);
    }

    @Override
    public boolean finished(float time) {
        return time - start > duration || marks.stream().allMatch(m -> m.filled);
    }

    @Override
    public void tick(ClientLevel level, float time) {
        for (Mark mark : marks) {
            mark.filled = switch (mark.part) {
                case CHALK -> chalked(level, mark.pos);
                case PILLAR -> level.getBlockState(mark.pos).getBlock() instanceof PillarBlock;
                case PEDESTAL -> level.getBlockState(mark.pos).getBlock() instanceof PedestalBlock;
                case FOCUS -> level.getBlockState(mark.pos).is(ModBlocks.get("ritual_focus"));
            };
        }
    }

    @Override
    public void draw(Canvas canvas, float time, float partial) {
        float age = time - start;
        float fade = Mth.clamp(age / 8, 0, 1) * Mth.clamp((duration - age) / 40, 0, 1);
        float pulse = 0.75F + 0.25F * Mth.sin(time * 0.15F);
        for (Mark mark : marks) {
            if (mark.filled) {
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(mark.pos);
            switch (mark.part) {
                case CHALK -> slab(canvas, at.add(0, 0.03, 0), 0.34, 0.05, 0x9FE8FF, 0x2670E0, fade * pulse);
                case PILLAR -> slab(canvas, at.add(0, 0.04, 0), 0.34, 0.92, 0xC8B8FF, 0x6440D8, fade * pulse * 0.8F);
                case PEDESTAL -> slab(canvas, at.add(0, 0.02, 0), 0.3, 0.86, 0xFFD27A, 0xD08408, fade * pulse);
                case FOCUS -> slab(canvas, at.add(0, 0.02, 0), 0.5, 0.5, 0xFFF2B0, 0xD08408, fade * pulse);
            }
        }
    }

    private static final class Mark {
        final BlockPos pos;
        final Circle.Part part;
        boolean filled;

        Mark(BlockPos pos, Circle.Part part) {
            this.pos = pos;
            this.part = part;
        }
    }
}
