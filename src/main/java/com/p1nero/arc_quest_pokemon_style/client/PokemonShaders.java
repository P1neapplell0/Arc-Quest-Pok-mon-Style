package com.p1nero.arc_quest_pokemon_style.client;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.p1nero.arc_quest_pokemon_style.ArcQuestPokemonStyleMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;

import java.io.IOException;

/** Registers and dispatches custom GLSL 150 SDF shaders for Pokémon UI surfaces, progress bars, and Poké Balls. */
public final class PokemonShaders {
    private static final int DOUBLE_ARC = 8;
    private static ShaderInstance roundedBox;
    private static ShaderInstance pokeBall;
    private static ShaderInstance progressBar;

    private static final ByteBufferBuilder QUAD_BUFFER = new ByteBufferBuilder(512);

    private PokemonShaders() {
    }

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(ArcQuestPokemonStyleMod.MOD_ID, "pk_rounded_box"),
                        DefaultVertexFormat.POSITION_TEX),
                shader -> roundedBox = shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(ArcQuestPokemonStyleMod.MOD_ID, "pk_pokeball"),
                        DefaultVertexFormat.POSITION_TEX),
                shader -> pokeBall = shader);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(ArcQuestPokemonStyleMod.MOD_ID, "pk_progress"),
                        DefaultVertexFormat.POSITION_TEX),
                shader -> progressBar = shader);
    }

    public static boolean isReady() {
        return roundedBox != null && pokeBall != null && progressBar != null;
    }

    public record BoxSpec(
            float padX,
            float padY,
            float radius,
            float borderWidth,
            float skewX,
            float accentWidth,
            float watermarkMode,
            float opacity,
            int fillTopArgb,
            int fillBottomArgb,
            int borderArgb,
            int innerHighlightArgb,
            int glowArgb,
            int accentArgb,
            int shadowArgb,
            float shadowOffsetX,
            float shadowOffsetY,
            int watermarkArgb
    ) {
    }

    public static void drawRoundedBox(GuiGraphics graphics, float x, float y, float w, float h, BoxSpec spec) {
        if (w <= 0f || h <= 0f || !Float.isFinite(spec.opacity()) || spec.opacity() <= 0.003f) return;
        ShaderInstance shader = roundedBox;
        if (shader == null) {
            int fallback = (Math.round(((spec.fillTopArgb() >>> 24) & 255) * spec.opacity()) << 24)
                    | (spec.fillTopArgb() & 0xFFFFFF);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), fallback);
            return;
        }
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(() -> shader);

        setVec2(shader, "Size", w, h);
        setVec2(shader, "Pad", spec.padX(), spec.padY());
        setFloat(shader, "Radius", spec.radius());
        setFloat(shader, "BorderWidth", spec.borderWidth());
        setFloat(shader, "SkewX", spec.skewX());
        setFloat(shader, "AccentWidth", spec.accentWidth());
        setFloat(shader, "WatermarkMode", spec.watermarkMode());
        setFloat(shader, "Opacity", clampUnit(spec.opacity()));
        setColor(shader, "FillTop", spec.fillTopArgb());
        setColor(shader, "FillBottom", spec.fillBottomArgb());
        setColor(shader, "BorderColor", spec.borderArgb());
        setColor(shader, "InnerHighlight", spec.innerHighlightArgb());
        setColor(shader, "GlowColor", spec.glowArgb());
        setColor(shader, "AccentColor", spec.accentArgb());
        setColor(shader, "ShadowColor", spec.shadowArgb());
        setVec2(shader, "ShadowOffset", spec.shadowOffsetX(), spec.shadowOffsetY());
        setColor(shader, "WatermarkColor", spec.watermarkArgb());

        float qx = x - spec.padX();
        float qy = y - spec.padY();
        float qw = w + spec.padX() * 2f;
        float qh = h + spec.padY() * 2f;
        drawQuad(graphics.pose().last().pose(), qx, qy, qw, qh);
    }

    public static void drawPokeBall(GuiGraphics graphics, float x, float y, float w, float h,
                                    int variant, int topRgb, int outlineRgb, float opacity) {
        drawPokeBall(graphics, x, y, w, h, variant, topRgb, outlineRgb, opacity, 0f);
    }

    static void drawMarker(GuiGraphics graphics, float opening, float opacity) {
        float extent = 5.5f + 2.75f * opening;
        drawPokeBall(graphics, -extent, -extent, extent * 2f, extent * 2f,
                DOUBLE_ARC, 0xFFE28B, 0x19232C, opacity, opening);
    }

    private static void drawPokeBall(GuiGraphics graphics, float x, float y, float w, float h,
                                     int variant, int topRgb, int outlineRgb, float opacity, float opening) {
        if (w <= 0f || h <= 0f || !Float.isFinite(opacity) || opacity <= 0.003f) return;
        ShaderInstance shader = pokeBall;
        if (shader == null) {
            if (variant == DOUBLE_ARC) return;
            int argb = (Math.round(255f * clampUnit(opacity)) << 24) | (topRgb & 0xFFFFFF);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), argb);
            return;
        }
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(() -> shader);

        setFloat(shader, "BallVariant", variant);
        if (variant == DOUBLE_ARC) setVec2(shader, "MarkerGeometry", w * 0.5f, opening);
        setFloat(shader, "Opacity", clampUnit(opacity));
        setColor(shader, "TopColor", 0xFF000000 | (topRgb & 0xFFFFFF));
        setColor(shader, "OutlineColor", 0xFF000000 | (outlineRgb & 0xFFFFFF));

        drawQuad(graphics.pose().last().pose(), x, y, w, h);
    }

    public static void drawProgress(GuiGraphics graphics, float x, float y, float w, float h,
                                    float fraction, int trackArgb, int borderArgb,
                                    int fillTopRgb, int fillBottomRgb, float opacity) {
        if (w <= 0f || h <= 0f || !Float.isFinite(opacity) || opacity <= 0.003f) return;
        ShaderInstance shader = progressBar;
        if (shader == null) {
            int track = (Math.round(255f * clampUnit(opacity)) << 24) | (trackArgb & 0xFFFFFF);
            graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), track);
            return;
        }
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.setShader(() -> shader);

        setVec2(shader, "Size", w, h);
        setFloat(shader, "Fraction", clampUnit(fraction));
        setFloat(shader, "Opacity", clampUnit(opacity));
        setColor(shader, "TrackColor", trackArgb);
        setColor(shader, "BorderColor", borderArgb);
        setColor(shader, "FillTop", 0xFF000000 | (fillTopRgb & 0xFFFFFF));
        setColor(shader, "FillBottom", 0xFF000000 | (fillBottomRgb & 0xFFFFFF));

        drawQuad(graphics.pose().last().pose(), x, y, w, h);
    }

    private static void drawQuad(Matrix4f matrix, float x, float y, float w, float h) {
        BufferBuilder quad = new BufferBuilder(QUAD_BUFFER, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        try {
            quad.addVertex(matrix, x, y, 0f).setUv(0f, 0f);
            quad.addVertex(matrix, x, y + h, 0f).setUv(0f, 1f);
            quad.addVertex(matrix, x + w, y + h, 0f).setUv(1f, 1f);
            quad.addVertex(matrix, x + w, y, 0f).setUv(1f, 0f);
            BufferUploader.drawWithShader(quad.buildOrThrow());
        } finally {
            QUAD_BUFFER.clear();
            RenderSystem.enableCull();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }
    }

    private static void setFloat(ShaderInstance shader, String name, float value) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) uniform.set(value);
    }

    private static void setVec2(ShaderInstance shader, String name, float a, float b) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) uniform.set(a, b);
    }

    private static void setColor(ShaderInstance shader, String name, int argb) {
        Uniform uniform = shader.getUniform(name);
        if (uniform != null) {
            float r = ((argb >> 16) & 255) / 255f;
            float g = ((argb >> 8) & 255) / 255f;
            float b = (argb & 255) / 255f;
            float a = ((argb >>> 24) & 255) / 255f;
            uniform.set(r, g, b, a);
        }
    }

    private static float clampUnit(float value) {
        return Float.isFinite(value) ? Math.max(0f, Math.min(1f, value)) : 0f;
    }
}
