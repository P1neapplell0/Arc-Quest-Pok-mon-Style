#version 150

uniform vec4 ColorModulator;
uniform vec2 Size;
uniform float Fraction;
uniform float Opacity;
uniform vec4 TrackColor;
uniform vec4 BorderColor;
uniform vec4 FillTop;
uniform vec4 FillBottom;

in vec2 texCoord0;
out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 halfSize, float r) {
    vec2 q = abs(p) - halfSize + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

void main() {
    vec2 pos = texCoord0 * Size;
    vec2 halfSize = Size * 0.5;
    float r = halfSize.y;
    float d = sdRoundedBox(pos - halfSize, halfSize, r);
    float halfAa = max(fwidth(d) * 0.5, 0.14);

    float outerMask = 1.0 - smoothstep(-halfAa, halfAa, d);
    if (outerMask < 0.003) discard;

    float bw = Size.y < 5.0 ? max(0.75, Size.y * 0.22) : clamp(Size.y * 0.18, 1.0, 1.75);
    float innerMask = 1.0 - smoothstep(-halfAa, halfAa, d + bw);

    vec3 interior = TrackColor.rgb;
    float frac = clamp(Fraction, 0.0, 1.0);
    if (frac > 0.001) {
        float innerW = max(1.0, Size.x - bw * 2.0);
        float innerH = max(1.0, Size.y - bw * 2.0);
        float fillW = clamp(max(innerH * 0.75, innerW * frac), 0.0, innerW);
        vec2 fHalf = vec2(fillW * 0.5, innerH * 0.5);
        vec2 fCenter = vec2(bw + fillW * 0.5, halfSize.y);
        float dFill = sdRoundedBox(pos - fCenter, fHalf, fHalf.y);
        float fillMask = 1.0 - smoothstep(-halfAa, halfAa, dFill);
        if (fillMask > 0.001) {
            float ty = clamp((pos.y - bw) / innerH, 0.0, 1.0);
            vec3 fCol = mix(FillTop.rgb, FillBottom.rgb, ty);
            // Crisp Pokemon HP-bar top glossy highlight strip
            float gloss = (1.0 - smoothstep(0.0, 0.36, ty)) * 0.42;
            fCol = mix(fCol, vec3(1.0), gloss);
            interior = mix(interior, fCol, fillMask);
        }
    }

    float borderCov = clamp(outerMask - innerMask, 0.0, 1.0);
    vec4 fillPremul = vec4(interior * TrackColor.a, TrackColor.a) * innerMask;
    vec4 borderPremul = vec4(BorderColor.rgb * BorderColor.a, BorderColor.a) * borderCov;
    vec4 shapePremul = fillPremul + borderPremul;
    if (shapePremul.a < 0.003) discard;
    vec4 outCol = vec4(shapePremul.rgb / shapePremul.a, shapePremul.a * Opacity) * ColorModulator;
    if (outCol.a < 0.003) discard;
    fragColor = outCol;
}
