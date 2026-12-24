#version 330
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

float bell(float x) { return exp(-x*x); }
void main() {
    vec3 night = texture(Sampler0, texCoord0).rgb;
    float latitude = 90.0 - 180.0*texCoord0.y;
    float az = 6.28318530718*texCoord0.x;
    float time = ColorModulator.x;
    vec3 glow = vec3(0.0);
    int eventState=int(floor(ColorModulator.y+0.5));
    float strength=clamp(ColorModulator.z,0.0,1.0);
    float festival=eventState==4 ? strength:0.0;
    // Three coherent curtains: slow sweeping edge, folded fine rays and violet high-altitude fringe.
    // 6 trigonometric expressions per ribbon rather than the old 11; retain layers, no render-scale cut.
    if (latitude>0.0 && latitude<86.0) {
        float fade = smoothstep(0.0,12.0,latitude)*(1.0-smoothstep(69.0,86.0,latitude));
        for (int i=0; i<3; ++i) {
            float k=float(i);
            float a=az+1.93*k+0.0015*latitude;
            float fold=sin(7.0*a-2.0*time);
            float edge=17.0+15.0*k+9.2*sin(2.0*a+time)+4.2*sin(5.0*a+fold-2.0*time);
            float y=latitude-edge;
            float rays=0.70+0.21*sin(88.0*a+3.8*fold-6.0*time)+0.09*sin(207.0*a+8.0*fold+8.0*time);
            float power=fade*rays*(0.78+0.22*cos(4.0*a+2.0*time));
            vec3 tint=i==0 ? vec3(0.045,0.82,0.52) : i==1 ? vec3(0.05,0.66,0.88) : vec3(0.31,0.40,0.77);
            if(i==0)tint=mix(tint,vec3(0.90,0.53,0.15),festival*.86);
            float curtain=bell(y/(y<0.0 ? 1.65 : 9.5));
            float brightEdge=bell(y/1.9);
            float fringe=bell((y-10.0)/7.0);
            glow+=power*(tint*(0.83*curtain+0.67*brightEdge)+vec3(0.28,0.08,0.50)*fringe);
        }
    }
    if(eventState==1) {
        glow*=1.0+0.50*strength;
        glow+=strength*vec3(0.018,0.07,0.055)*bell((latitude-45.0)/28.0);
    }
    if(eventState==2) {
        glow*=1.0-0.7*strength;
        vec3 storm=vec3(0.19,0.24,0.35)+vec3(0.16,0.17,0.19)*bell(latitude/26.0);
        night=mix(night,storm,0.57*strength);
    }
    if(eventState==3 && latitude>8.0) {
        // Fade trails out before the edge rather than clipping at a latitude line.
        float meteorLatitudeFade=smoothstep(8.0,15.0,latitude)*(1.0-smoothstep(82.0,89.0,latitude));
        for(int i=0;i<9;i++){
            float k=float(i);
            float progress=fract(time*(9.0/6.28318530718)+0.121*k);
            float env=smoothstep(0.0,0.20,progress)*(1.0-smoothstep(0.55,0.92,progress));
            float a0=0.6981317*k+0.55*progress;
            float ax=atan(sin(az-a0),cos(az-a0));
            float ly=latitude-(47.0+16.0*sin(2.4*k)-progress*22.0);
            float trail=bell((ax+0.006*ly)/0.018)*bell(ly/4.5);
            glow+=vec3(0.6,0.76,1.0)*trail*env*strength*meteorLatitudeFade*0.52;
        }
    }
    if(eventState==4) {
        glow+=strength*vec3(0.16,0.085,0.025)*bell(latitude/26.0);
    }
    // Fixed artificial inner sun, separate from the aurora. Eclipse darkens it continuously.
    float latRad=radians(latitude);
    float sunLat=radians(42.0);
    float dist=degrees(acos(clamp(sin(latRad)*sin(sunLat)+cos(latRad)*cos(sunLat)*cos(az-2.40),-1.0,1.0)));
    float eclipse=eventState==5 ? strength:0.0;
    float disk=1.0-smoothstep(2.1,2.38,dist);
    float halo=bell(dist/8.0)*0.25+bell(dist/3.2)*0.14;
    vec3 sun=vec3(1.0,0.84,0.55)*halo+vec3(1.0,0.96,0.80)*disk;
    sun+=festival*vec3(0.96,0.51,0.13)*0.16*bell((dist-4.8)/2.1);
    vec3 corona=vec3(0.65,0.42,0.21)*bell((dist-2.4)/0.52)*0.34;
    vec3 base=night+(1.0-night)*glow;
    base*=1.0-0.48*eclipse;
    vec3 col=base+sun*(1.0-eclipse)+corona*eclipse;
    col=mix(col,base*0.50,disk*eclipse);
    fragColor=vec4(clamp(col,0.0,1.0)*vertexColor.rgb,1.0);
}
