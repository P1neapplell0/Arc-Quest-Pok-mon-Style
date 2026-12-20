#version 150

uniform vec4 ColorModulator;
uniform float BallVariant;
uniform vec2 MarkerGeometry;
uniform float Opacity;
uniform vec4 TopColor;
uniform vec4 OutlineColor;

in vec2 texCoord0;
out vec4 fragColor;

float sdSegment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
    return length(pa - ba * h);
}

float sdTriangle(vec2 p, vec2 a, vec2 b, vec2 c) {
    vec2 e0 = b - a, e1 = c - b, e2 = a - c;
    vec2 v0 = p - a, v1 = p - b, v2 = p - c;
    vec2 pq0 = v0 - e0 * clamp(dot(v0, e0) / dot(e0, e0), 0.0, 1.0);
    vec2 pq1 = v1 - e1 * clamp(dot(v1, e1) / dot(e1, e1), 0.0, 1.0);
    vec2 pq2 = v2 - e2 * clamp(dot(v2, e2) / dot(e2, e2), 0.0, 1.0);
    float s = sign(e0.x * e2.y - e0.y * e2.x);
    vec2 d = min(min(vec2(dot(pq0, pq0), s * (v0.x * e0.y - v0.y * e0.x)),
                     vec2(dot(pq1, pq1), s * (v1.x * e1.y - v1.y * e1.x))),
                     vec2(dot(pq2, pq2), s * (v2.x * e2.y - v2.y * e2.x)));
    return -sqrt(d.x) * sign(d.y);
}

void main() {
    // Map texCoord0 (0..1) -> (-1..1), y pointing down
    vec2 p = texCoord0 * 2.0 - 1.0;

    if (BallVariant > 7.5) {
        vec2 local = abs(p) * MarkerGeometry.x;
        float opening = MarkerGeometry.y;
        vec2 arc = local - vec2(0.0, 2.1 * opening);
        float radius = mix(4.25, 4.9, opening);
        vec2 tip = normalize(vec2(1.0, mix(0.23, 0.58, opening)));
        float arcDist = arc.y * tip.x < arc.x * tip.y
                ? length(arc - tip * radius) : abs(length(arc) - radius);
        float buttonDist = abs(length(local) - 1.85);
        float aa = clamp(fwidth(p.x) * MarkerGeometry.x * 0.5, 0.01, 0.45);
        float rim = 1.0 - smoothstep(-aa, aa, min(arcDist - 0.94, buttonDist - 0.68));
        float line = 1.0 - smoothstep(-aa, aa, min(arcDist - 0.53, buttonDist - 0.36));
        float alpha = mix(rim * 0.808, 1.0, line);
        if (alpha < 0.003) discard;
        fragColor = vec4(mix(OutlineColor.rgb, TopColor.rgb, line), alpha * Opacity) * ColorModulator;
        return;
    }

    // Variant 5: Crisp directional waypoint pointer triangle (pointing UP in local marker space)
    if (BallVariant > 4.5 && BallVariant < 5.5) {
        float dTri = sdTriangle(p, vec2(0.0, -0.78), vec2(-0.70, 0.56), vec2(0.70, 0.56)) - 0.09;
        float aa = max(fwidth(dTri) * 0.55, 0.02);
        float outerMask = 1.0 - smoothstep(-aa, aa, dTri);
        if (outerMask < 0.003) discard;
        float innerMask = 1.0 - smoothstep(-aa, aa, dTri + 0.21);
        vec3 fillRgb = mix(min(TopColor.rgb * 1.15, vec3(1.0)), TopColor.rgb * 0.78, clamp((p.y + 0.7) / 1.3, 0.0, 1.0));
        vec3 col = mix(OutlineColor.rgb, fillRgb, innerMask);
        fragColor = vec4(col, outerMask * Opacity) * ColorModulator;
        return;
    }

    // Variant 6: Dialogue bounce continue indicator (pointing DOWN)
    if (BallVariant >= 5.5 && BallVariant < 6.5) {
        float dTri = sdTriangle(p, vec2(0.0, 0.72), vec2(0.76, -0.54), vec2(-0.76, -0.54)) - 0.10;
        float aa = max(fwidth(dTri) * 0.55, 0.02);
        float outerMask = 1.0 - smoothstep(-aa, aa, dTri);
        if (outerMask < 0.003) discard;
        float innerMask = 1.0 - smoothstep(-aa, aa, dTri + 0.20);
        vec3 fillRgb = mix(min(TopColor.rgb * 1.16, vec3(1.0)), TopColor.rgb * 0.84, clamp((p.y + 0.55) / 1.25, 0.0, 1.0));
        vec3 col = mix(OutlineColor.rgb, fillRgb, innerMask);
        fragColor = vec4(col, outerMask * Opacity) * ColorModulator;
        return;
    }

    // Variant 7: Crisp directional arrow (pointing RIGHT; caller rotates PoseStack)
    if (BallVariant >= 6.5) {
        float dTri = sdTriangle(p, vec2(0.68, 0.0), vec2(-0.54, -0.72), vec2(-0.54, 0.72)) - 0.10;
        float aa = max(fwidth(dTri) * 0.55, 0.025);
        float outerMask = 1.0 - smoothstep(-aa, aa, dTri);
        if (outerMask < 0.003) discard;
        fragColor = vec4(TopColor.rgb, outerMask * Opacity) * ColorModulator;
        return;
    }

    // Exact 32x32 approved Pokeball proportions:
    // Outer circle r = 13.8/16 = 0.8625, stroke = 2.2/16 (half = 0.06875 -> outer 0.931, inner 0.794)
    // Belt height = 3.0/16 = 0.1875 (|y| <= 0.09375)
    // Button outer dark r = 4.5/16 = 0.28125, inner white r = 2.6/16 = 0.1625
    float r = length(p);
    float aa = max(fwidth(r) * 0.55, 0.016);

    float outerEdge = 0.931;
    float innerEdge = 0.794;
    float outerMask = 1.0 - smoothstep(outerEdge - aa, outerEdge + aa, r);
    if (outerMask < 0.003) discard;

    float innerMask = 1.0 - smoothstep(innerEdge - aa, innerEdge + aa, r);

    // Base top dome colors
    vec3 upperCol = TopColor.rgb;
    if (BallVariant < 0.5) {
        // Classic Poke Ball (#E63926)
        upperCol = vec3(0.902, 0.224, 0.149);
    } else if (BallVariant < 1.5) {
        // Great Ball (cobalt blue #2563EB + red angled side stripes #E63926)
        upperCol = vec3(0.145, 0.388, 0.922);
        float sL = sdSegment(p, vec2(-0.84, -0.34), vec2(-0.28, -0.72)) - 0.125;
        float sR = sdSegment(p, vec2(0.84, -0.34), vec2(0.28, -0.72)) - 0.125;
        float stripe = 1.0 - smoothstep(-aa, aa, min(sL, sR));
        upperCol = mix(upperCol, vec3(0.902, 0.224, 0.149), stripe);
    } else if (BallVariant < 2.5) {
        // Ultra Ball (charcoal #272C38 + golden yellow arch #FACC15)
        upperCol = vec3(0.153, 0.173, 0.220);
        float dArch = abs(length(vec2(p.x, min(p.y + 0.36, 0.0))) - 0.5375) - 0.10;
        if (p.y > -0.36) {
            dArch = min(dArch, abs(abs(p.x) - 0.5375) - 0.10);
        }
        float archMask = 1.0 - smoothstep(-aa, aa, dArch);
        upperCol = mix(upperCol, vec3(0.980, 0.800, 0.082), archMask);
    } else if (BallVariant < 3.5) {
        // Master Ball (purple #7C3AED + pink side circles #EC4899 + white 'M')
        upperCol = vec3(0.486, 0.227, 0.929);
        float spotL = length(p - vec2(-0.6125, -0.4875)) - 0.25;
        float spotR = length(p - vec2(0.6125, -0.4875)) - 0.25;
        float spotMask = 1.0 - smoothstep(-aa, aa, min(spotL, spotR));
        upperCol = mix(upperCol, vec3(0.925, 0.282, 0.600), spotMask);
        float m1 = sdSegment(p, vec2(-0.225, -0.325), vec2(-0.225, -0.650));
        float m2 = sdSegment(p, vec2(-0.225, -0.650), vec2(0.0, -0.4375));
        float m3 = sdSegment(p, vec2(0.0, -0.4375), vec2(0.225, -0.650));
        float m4 = sdSegment(p, vec2(0.225, -0.650), vec2(0.225, -0.325));
        float dM = min(min(m1, m2), min(m3, m4)) - 0.056;
        float mMask = 1.0 - smoothstep(-aa, aa, dM);
        upperCol = mix(upperCol, vec3(1.0), mMask);
    }

    // Subtle upper dome specular highlight (except Master Ball M area)
    if (BallVariant < 2.5 || BallVariant > 3.5) {
        vec2 specP = (p - vec2(-0.26, -0.48)) / vec2(0.26, 0.13);
        float specMask = (1.0 - smoothstep(0.6, 1.15, length(specP))) * 0.34;
        upperCol = mix(upperCol, vec3(1.0), specMask);
    }

    // Lower white dome with soft cool bottom shading (#D4DEEA)
    vec3 lowerCol = vec3(1.0);
    float shadeCurve = smoothstep(0.38, 0.72, p.y + 0.18 * (1.0 - p.x * p.x));
    lowerCol = mix(lowerCol, vec3(0.831, 0.871, 0.918), shadeCurve);

    float halfSplit = smoothstep(-aa, aa, p.y);
    vec3 bodyCol = mix(upperCol, lowerCol, halfSplit);

    // Horizontal belt (|y| <= 0.09375)
    float beltMask = 1.0 - smoothstep(0.09375 - aa, 0.09375 + aa, abs(p.y));
    bodyCol = mix(bodyCol, OutlineColor.rgb, beltMask);

    // Outer ring border
    vec3 finalCol = mix(OutlineColor.rgb, bodyCol, innerMask);

    // Centered button (dark outer r = 0.28125, crisp white inner r = 0.1625)
    float btnDark = 1.0 - smoothstep(0.28125 - aa, 0.28125 + aa, r);
    float btnLight = 1.0 - smoothstep(0.1625 - aa, 0.1625 + aa, r);
    finalCol = mix(finalCol, OutlineColor.rgb, btnDark);
    finalCol = mix(finalCol, vec3(1.0), btnLight);

    fragColor = vec4(finalCol, outerMask * Opacity) * ColorModulator;
}
