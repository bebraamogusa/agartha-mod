#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 stamp = texture(Sampler0, texCoord0);
    vec4 tint = vertexColor * ColorModulator;
    float a = stamp.a * tint.a;
    if (a < 0.02) discard;
    // The original atlas art encodes dim gilding and a bright neutral core. The provider
    // supplies unique color and a smooth age envelope; no global uniforms, time or screen pass.
    float core = smoothstep(0.64, 0.98, stamp.r);
    vec3 hue = mix(tint.rgb, vec3(0.95, 0.98, 1.0), core * 0.32);
    vec4 color = vec4(clamp(stamp.rgb * hue, 0.0, 1.0), a);
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
