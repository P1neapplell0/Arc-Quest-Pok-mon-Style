#version 150

uniform vec4 ColorModulator;
uniform vec2 Size;
uniform vec2 Pad;
uniform float Radius;
uniform float BorderWidth;
uniform float SkewX;
uniform float AccentWidth;
uniform float WatermarkMode;
uniform float Opacity;
uniform vec4 FillTop;
uniform vec4 FillBottom;
uniform vec4 BorderColor;
uniform vec4 InnerHighlight;
uniform vec4 GlowColor;
uniform vec4 AccentColor;
uniform vec4 ShadowColor;
uniform vec2 ShadowOffset;
uniform vec4 WatermarkColor;

in vec2 texCoord0;
out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float sdArcCap(vec2 p, float radius, float halfThick, float minAbsY) {
    float r = length(p);
    float ringDist = abs(r - radius) - halfThick;
    if (abs(p.y) >= minAbsY) {
        return ringDist;
    }
    float capX = sqrt(max(0.0, radius * radius - minAbsY * minAbsY));
    vec2 capPos = vec2(p.x >= 0.0 ? capX : -capX, p.y >= 0.0 ? minAbsY : -minAbsY);
    return length(p - capPos) - halfThick;
}

// Single-color Pokemon League emblem silhouette tilted -18 deg (exact match to approved HTML SVG)
// Coordinate q is in [-50, 50] where (0,0) is emblem center.
float sdLeagueEmblem(vec2 q) {
    // Rotate by +18 deg to evaluate in unrotated space (visually tilts -18 deg)
    float c = 0.9510565;
    float s = 0.3090170;
    vec2 p = vec2(c * q.x - s * q.y, s * q.x + c * q.y);

    float r = length(p);
    // 1. Dual outer thin arcs (r = 45.5, stroke = 2.6 -> halfThick = 1.3, gap |y| < 8.68)
    float dOuterArc = sdArcCap(p, 45.5, 1.3, 8.68);

    // 2. Solid upper hemisphere (r <= 38, y <= -4.0, cutout r >= 14.5)
    float dUpper = max(max(r - 38.0, p.y + 4.0), 14.5 - r);

    // 3. Hollow lower arc ring (28.5 <= r <= 38.0, y >= 4.0)
    float dLower = max(max(r - 38.0, 28.5 - r), 4.0 - p.y);

    // 4. Center button circle (r <= 8.5)
    float dCenter = r - 8.5;

    return min(min(dOuterArc, dUpper), min(dLower, dCenter));
}

vec4 blendOver(vec4 top, vec4 bottom) {
    float outA = top.a + bottom.a * (1.0 - top.a);
    if (outA < 0.0001) return vec4(0.0);
    vec3 outRgb = (top.rgb * top.a + bottom.rgb * bottom.a * (1.0 - top.a)) / outA;
    return vec4(outRgb, outA);
}

void main() {
    vec2 totalSize = Size + Pad * 2.0;
    vec2 pos = texCoord0 * totalSize - Pad;

    // When Pad == 0 and ShadowOffset.y > 0, reserve the bottom shadow lip inside [0, Size]
    // so buttons, cards, and tabs keep Switch-style hard depth without escaping widget bounds.
    bool hasPad = (Pad.x > 0.01 || Pad.y > 0.01);
    float lipY = (!hasPad && ShadowColor.a > 0.001 && ShadowOffset.y > 0.01 && Size.y > ShadowOffset.y + 4.0)
            ? ShadowOffset.y : 0.0;
    vec2 faceSize = vec2(Size.x, Size.y - lipY);
    float skewInsetX = (!hasPad && abs(SkewX) > 0.001)
            ? min(faceSize.x * 0.25, abs(SkewX) * faceSize.y * 0.5) : 0.0;
    vec2 halfSize = vec2(max(0.5, faceSize.x * 0.5 - skewInsetX), max(0.5, faceSize.y * 0.5));
    vec2 faceCenter = vec2(Size.x * 0.5, faceSize.y * 0.5);
    vec2 local = pos - faceCenter;

    // Apply optional horizontal skew (e.g. -10 deg mainline tabs)
    vec2 p = vec2(local.x - local.y * SkewX, local.y);
    float r = clamp(Radius, 0.0, min(halfSize.x, halfSize.y));
    float d = sdRoundedBox(p, halfSize, r);
    float halfAa = max(fwidth(d) * 0.5, 0.14);

    vec4 result = vec4(0.0);
    if (ShadowColor.a > 0.001 && (abs(ShadowOffset.x) > 0.01 || abs(ShadowOffset.y) > 0.01 || hasPad)) {
        vec2 localShadow = local - ShadowOffset;
        vec2 pShadow = vec2(localShadow.x - localShadow.y * SkewX, localShadow.y);
        float dShadow = sdRoundedBox(pShadow, halfSize, r);
        float hardShadowMask = 1.0 - smoothstep(-halfAa, halfAa * 1.15, dShadow);
        float shadowMask = hardShadowMask;
        if (hasPad) {
            float softShadowMask = (1.0 - smoothstep(-0.5, max(2.0, min(Pad.x, Pad.y)), dShadow)) * 0.34;
            shadowMask = max(hardShadowMask, softShadowMask);
        }
        result = vec4(ShadowColor.rgb, ShadowColor.a * shadowMask);
    }

    // Main body + border compositing (premultiplied to prevent dark/transparent inner edge halos)
    float outerMask = 1.0 - smoothstep(-halfAa, halfAa, d);
    if (outerMask > 0.001) {
        float bw = (BorderColor.a > 0.001 && BorderWidth > 0.001)
                ? min(BorderWidth, min(halfSize.x, halfSize.y)) : 0.0;
        float innerMask = bw > 0.001 ? (1.0 - smoothstep(-halfAa, halfAa, d + bw)) : outerMask;

        // Vertical gradient fill
        float ty = clamp(pos.y / max(faceSize.y, 1.0), 0.0, 1.0);
        vec4 fillCol = mix(FillTop, FillBottom, ty);

        // Subtle top-left radial theme glow (clean soft-lit mainline style)
        if (GlowColor.a > 0.001 && fillCol.a > 0.001) {
            vec2 gUv = vec2(pos.x / max(faceSize.x * 0.65, 1.0), pos.y / max(faceSize.y * 0.72, 1.0));
            float gFalloff = clamp(1.0 - length(gUv), 0.0, 1.0);
            gFalloff = gFalloff * gFalloff;
            fillCol = blendOver(vec4(GlowColor.rgb, GlowColor.a * gFalloff), fillCol);
        }

        // Single-color clipped Pokemon League emblem watermark
        if (WatermarkMode > 0.5 && WatermarkColor.a > 0.001 && fillCol.a > 0.001) {
            float wmSize;
            vec2 wmCenter;
            if (WatermarkMode < 1.5) {
                // Mode 1: Panel bottom-right watermark
                wmSize = clamp(min(faceSize.x, faceSize.y) * 0.74, 36.0, 98.0);
                wmCenter = vec2(faceSize.x - wmSize * 0.34, faceSize.y - wmSize * 0.34);
            } else {
                // Mode 2: Dialogue top-right watermark
                wmSize = clamp(faceSize.y * 1.12, 46.0, 86.0);
                wmCenter = vec2(faceSize.x - wmSize * 0.36, wmSize * 0.28);
            }
            vec2 q = (pos - wmCenter) * (100.0 / wmSize);
            if (length(q) < 52.0) {
                float dWm = sdLeagueEmblem(q);
                float wmAa = max(fwidth(dWm) * 0.55, 0.32);
                float wmMask = 1.0 - smoothstep(-wmAa, wmAa, dWm);
                if (wmMask > 0.001) {
                    fillCol = blendOver(vec4(WatermarkColor.rgb, WatermarkColor.a * wmMask), fillCol);
                }
            }
        }

        // Inset left vertical accent bar (clipped cleanly to rounded interior)
        if (AccentWidth > 0.01 && AccentColor.a > 0.001 && fillCol.a > 0.001) {
            float barRight = bw + AccentWidth;
            float xLocal = (pos.x - skewInsetX) - local.y * SkewX;
            float barMask = 1.0 - smoothstep(barRight - halfAa, barRight + halfAa, xLocal);
            if (barMask > 0.001) {
                fillCol = blendOver(vec4(AccentColor.rgb, AccentColor.a * barMask), fillCol);
            }
        }

        // Top inner specular highlight band (inset 0 1.5px 0)
        if (InnerHighlight.a > 0.001 && fillCol.a > 0.001 && faceSize.y > bw * 2.0 + 4.0) {
            float topDist = pos.y - bw;
            float hiMask = (1.0 - smoothstep(0.0, 1.8, topDist)) * smoothstep(-0.35, 0.25, topDist);
            if (hiMask > 0.001) {
                fillCol = blendOver(vec4(InnerHighlight.rgb, InnerHighlight.a * hiMask), fillCol);
            }
        }

        float borderCov = clamp(outerMask - innerMask, 0.0, 1.0);
        vec4 fillPremul = vec4(fillCol.rgb * fillCol.a, fillCol.a) * innerMask;
        vec4 borderPremul = vec4(BorderColor.rgb * BorderColor.a, BorderColor.a) * borderCov;
        vec4 shapePremul = fillPremul + borderPremul;
        if (shapePremul.a > 0.0001) {
            vec4 shapeCol = vec4(shapePremul.rgb / shapePremul.a, shapePremul.a);
            result = blendOver(shapeCol, result);
        }
    }

    result.a *= Opacity;
    result *= ColorModulator;
    if (result.a < 0.003) discard;
    fragColor = result;
}
