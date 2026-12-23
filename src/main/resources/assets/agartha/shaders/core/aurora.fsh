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
    if (latitude>0.0 && latitude<86.0) {
        float fade = smoothstep(0.0,12.0,latitude)*(1.0-smoothstep(66.0,86.0,latitude));
        for (int i=0; i<3; ++i) {
            float k=float(i);
            float a=az+1.93*k+0.002*latitude;
            float bend=sin(3.0*a+time)+0.4*sin(7.0*a-2.0*time);
            float edge=18.0+13.0*k+8.0*sin(2.0*a+time)+4.0*sin(5.0*a+bend-2.0*time)
                       +1.6*sin(12.0*a+3.0*time);
            float y=latitude-edge;
            float fold=a+0.04*sin(8.0*a+time)+0.006*sin(23.0*a-3.0*time);
            float rays=0.68+0.16*sin(88.0*fold-6.0*time)+0.11*sin(207.0*fold+8.0*time)
                         +0.05*cos(433.0*fold-14.0*time);
            float power=fade*rays*(0.68+0.32*cos(4.0*a+2.0*time));
            vec3 tint=i==2 ? vec3(0.31,0.44,0.78) : mix(vec3(0.03,0.87,0.54),vec3(0.06,0.7,0.91),k);
            glow+=power*(tint*(bell(y/(y<0.0 ? 1.65 : 9.0))+0.55*bell(y/2.5))
                          +vec3(0.38,0.09,0.52)*bell((y-10.0)/7.0));
        }
    }
    int eventState=int(floor(ColorModulator.y+0.5));
    float strength=clamp(ColorModulator.z,0.0,1.0);
    if(eventState==1) {
        glow*=1.0+0.50*strength;
        glow+=strength*vec3(0.018,0.07,0.055)*bell((latitude-45.0)/28.0);
    }
    if(eventState==2) {
        glow*=1.0-0.7*strength;
        vec3 storm=vec3(0.19,0.24,0.35)+vec3(0.16,0.17,0.19)*bell(latitude/26.0);
        night=mix(night,storm,0.68*strength);
    }
    if(eventState==3 && latitude>8.0) {
        for(int i=0;i<5;i++){
            float k=float(i);
            float progress=fract(time*1.51+0.197*k);
            float env=smoothstep(0.0,0.20,progress)*(1.0-smoothstep(0.55,0.92,progress));
            float a0=1.13*k+0.55*progress;
            float ax=atan(sin(az-a0),cos(az-a0));
            float ly=latitude-(52.0+12.0*sin(2.4*k)-progress*22.0);
            float trail=bell((ax+0.006*ly)/0.012)*bell(ly/3.5);
            glow+=vec3(0.6,0.76,1.0)*trail*env*strength*0.52;
        }
    }
    if(eventState==4) {
        glow+=strength*vec3(0.16,0.073,0.022)*bell(latitude/15.0);
    }
    // A fixed artificial sun, separate from the aurora. No strobe.
    float latRad=radians(latitude);
    float sunLat=radians(42.0);
    float dist=degrees(acos(clamp(sin(latRad)*sin(sunLat)+cos(latRad)*cos(sunLat)*cos(az-2.40),-1.0,1.0)));
    float eclipse=eventState==5 ? strength:0.0;
    float disk=1.0-smoothstep(2.1,2.38,dist);
    float halo=bell(dist/8.0)*0.25+bell(dist/3.2)*0.14;
    vec3 sun=vec3(1.0,0.84,0.55)*halo+vec3(1.0,0.96,0.80)*disk;
    vec3 corona=vec3(0.65,0.42,0.21)*bell((dist-2.4)/0.52)*0.34;
    vec3 base=night+(1.0-night)*glow;
    base*=1.0-0.48*eclipse;
    vec3 col=base+sun*(1.0-eclipse)+corona*eclipse;
    col=mix(col,base*0.50,disk*eclipse);
    fragColor=vec4(clamp(col,0.0,1.0)*vertexColor.rgb,1.0);
}
