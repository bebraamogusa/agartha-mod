#version 330

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

// The atlas contains hand-authored colored motifs, a dim outer filament and a pale
// inner core. Alpha carries a smooth CPU-side age envelope, never a global pulse.
// This pass is depth-tested, has no depth writes and cannot flash the whole screen.
void main() {
    vec4 stamp=texture(Sampler0,texCoord0);
    vec4 tint=vertexColor*ColorModulator;
    float a=stamp.a*tint.a;
    if(a<0.015)discard;
    vec3 rgb=stamp.rgb;
    float lumen=max(max(rgb.r,rgb.g),rgb.b);
    float pale=min(min(rgb.r,rgb.g),rgb.b);
    // Keep colored borders saturated even in bright snow. The pale core becomes
    // almost white only in the brightest painted pixels; a dark one-pixel keyline
    // is retained so each warning shape stays distinct against icy floor tiles.
    float core=smoothstep(.72,.97,pale)*smoothstep(.76,.98,lumen);
    float keyline=1.0-smoothstep(.09,.32,lumen);
    vec3 enhanced=mix(rgb,vec3(.98,.99,1.0),core*.33);
    enhanced=mix(enhanced,enhanced*.78,keyline*.42);
    fragColor=apply_fog(vec4(clamp(enhanced*tint.rgb,0.0,1.0),a),
        sphericalVertexDistance,cylindricalVertexDistance,FogEnvironmentalStart,FogEnvironmentalEnd,
        FogRenderDistanceStart,FogRenderDistanceEnd,FogColor);
}
