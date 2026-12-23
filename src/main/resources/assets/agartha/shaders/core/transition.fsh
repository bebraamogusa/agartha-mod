#version 330
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

float bell(float x) { return exp(-x*x); }
float hash(vec2 p) { return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453); }
void main() {
    // The full-effects screen sends phase, effect strength, return flag, and fade in RGBA.
    // Reduced effects instead use Minecraft's unmodified GUI_TEXTURED pipeline.
    float phase=vertexColor.r*6.28318530718;
    float amount=vertexColor.g;
    float home=step(0.5,vertexColor.b);
    vec2 uv=texCoord0;
    float rim=smoothstep(0.24,0.68,length(uv-vec2(0.5)));
    vec2 bend=vec2(sin(uv.y*34.0+phase),cos(uv.x*27.0-2.0*phase));
    // Subtle crystalline refraction confined to outer edges; the central walkway stays stable.
    vec2 refracted=clamp(uv+bend*rim*amount*0.0015,vec2(0.0),vec2(1.0));
    vec4 art=texture(Sampler0,refracted);
    float bandY=0.22+0.055*sin(uv.x*8.0+phase)+0.025*sin(uv.x*17.0-phase);
    float curtain=bell((uv.y-bandY)/0.085)*(0.55+0.45*sin(uv.x*33.0+phase));
    float glow=amount*curtain*0.105;
    vec3 tint=mix(vec3(0.09,0.68,0.84),vec3(0.88,0.43,0.14),home);
    vec3 col=art.rgb+(1.0-art.rgb)*tint*glow;
    // Sparse gently drifting glints, limited to the art and never a full-screen flash.
    vec2 grid=uv*vec2(35.0,19.0);
    vec2 cell=floor(grid);
    float seed=hash(cell);
    vec2 motion=vec2(sin(phase+seed*6.283),cos(phase+seed*5.7))*0.13;
    float dotGlow=1.0-smoothstep(0.012,0.053,length(fract(grid)-vec2(0.5)-motion));
    float glint=step(0.966,seed)*dotGlow*amount*0.17*(0.55+0.45*sin(phase+seed*6.283));
    col+=(1.0-col)*mix(vec3(0.64,0.92,1.0),vec3(1.0,0.82,0.51),home)*glint;
    float alpha=art.a*vertexColor.a;
    if(alpha==0.0)discard;
    fragColor=vec4(clamp(col,0.0,1.0),alpha)*ColorModulator;
}
