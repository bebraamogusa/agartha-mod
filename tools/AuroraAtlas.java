import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static java.lang.Math.*;

// Periodic longitude, equidistant latitude. Ribbons share a soft horizon but independent folds.
class AuroraAtlas {
    static int channel(double c) { return (int)clamp(c,0,255); }
    static double bell(double t) { return exp(-t*t); }
    public static void main(String[] args) throws Exception {
        int w=4096,h=w/2;
        var atlas=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        var random=new java.util.Random(2029);
        for(int x=0;x<w;x++){
            double t=2*PI*x/w;
            double drift=sin(3*t)+.48*sin(7*t+1)+.15*sin(19*t);
            double veil=.63+.21*sin(2*t+.7)+.13*sin(9*t);
            for(int y=0;y<h;y++){
                double lat=90.-180.*y/h;
                double haze=bell(lat/14);
                double dusk=bell((lat-2)/6)*pow(.5+.5*cos(t),6);
                double grain=random.nextDouble()*2;
                double r=6+46*haze+42*dusk+grain,g=10+53*haze+19*dusk+grain,b=31+75*haze+grain;
                if(lat>0 && lat<88){
                    double band=bell((lat-48-23*sin(t+.6))/10);
                    double dust=band*(.4+.22*sin(t*24+lat*.34)+.18*cos(t*43-lat*.26));
                    r+=17*dust; g+=15*dust; b+=42*dust;
                }
                atlas.setRGB(x,y,channel(r)<<16|channel(g)<<8|channel(b));
            }
        }
        for(int i=0;i<6800;i++){
            int x=random.nextInt(w),y=(int)(h*(.5-asin(random.nextDouble())/PI));
            if(y>h/2-47 || y<6) continue;
            double size=i<90?1.15:i<650?.75:.46;
            double power=65+random.nextInt(175);
            for(int j=-4;j<=4;j++) for(int k=-4;k<=4;k++){
                int u=floorMod(x+j,w), v=y+k, rgb=atlas.getRGB(u,v);
                double light=power*(exp(-(j*j+k*k)/(size*size))+(i<90?.14*exp(-.12*(j*j+k*k)):0));
                atlas.setRGB(u,v,channel((rgb>>16&255)+light)<<16|channel((rgb>>8&255)+light)<<8|channel((rgb&255)+light*1.12));
            }
        }
        File file=new File("src/main/resources/assets/agartha/textures/environment/aurora.png");
        file.getParentFile().mkdirs();
        ImageIO.write(atlas,"png",file);
    }
}
