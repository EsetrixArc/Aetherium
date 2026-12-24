package dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Light, mist and shadow. Extends RenderStateShard only to reach its shards. */
final class SpellRenderTypes extends RenderStateShard {
    /** Additive colour: trails, rings, edges. Never writes depth, so layers add up. */
    static final RenderType GLOW = RenderType.create("atherium_glow", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** See-through colour: the body of a trail, which has to read against a noon sky. */
    static final RenderType VEIL = RenderType.create("atherium_veil", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** A wash over everything drawn so far: the sky going dark. */
    static final RenderType SHADE = RenderType.create("atherium_shade", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 256, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** A sky of our own: only where nothing nearer has been drawn. */
    static final RenderType SKY = RenderType.create("atherium_sky", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 4096, false, false, RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** Big solid things far off: they hide what is behind them, and fog does not swallow them. */
    private static final Function<ResourceLocation, RenderType> SOLID = Util.memoize(texture -> RenderType.create(
            "atherium_solid", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 4096, false, true,
            RenderType.CompositeState.builder()
                    .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    static RenderType solid(ResourceLocation texture) {
        return SOLID.apply(texture);
    }

    private static final Function<ResourceLocation, RenderType> LIT = Util.memoize(
            texture -> textured("atherium_light", texture, LIGHTNING_TRANSPARENCY));
    private static final Function<ResourceLocation, RenderType> MIST = Util.memoize(
            texture -> textured("atherium_mist", texture, TRANSLUCENT_TRANSPARENCY));

    /** A glowing picture: magic circles and soft lights. */
    static RenderType light(ResourceLocation texture) {
        return LIT.apply(texture);
    }

    /** A see-through picture: clouds. */
    static RenderType mist(ResourceLocation texture) {
        return MIST.apply(texture);
    }

    private static RenderType textured(String name, ResourceLocation texture, TransparencyStateShard blend) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false,
                false, RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(texture, true, false))
                        .setTransparencyState(blend)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    private SpellRenderTypes() {
        super("", () -> {}, () -> {});
    }
}
