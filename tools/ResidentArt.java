import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.util.HashMap;

public class ResidentArt {
    private static final BufferedImage sheet = new BufferedImage(864,576,BufferedImage.TYPE_INT_RGB);
    private static int slot;
    private void face(int x,int y,int u,int v,int w,int h,boolean mirror) {
        var g=sheet.createGraphics();
        int left=slot*288+144+x*8, top=32+y*8;
        g.drawImage(skin,left,top,left+w*8,top+h*8,mirror?u+w:u,v,mirror?u:u+w,v+h,null);
        g.dispose();
    }
    private final BufferedImage skin = new BufferedImage(128,64,BufferedImage.TYPE_INT_ARGB);
    private final HashMap<Character,Integer> palette = new HashMap<>();

    private void colors(String keys,String hex) {
        String[] values=hex.split(" ");
        for(int i=0;i<keys.length();i++) palette.put(keys.charAt(i),0xff000000|Integer.parseInt(values[i],16));
    }
    private void paint(int x,int y,String... rows) {
        for(int j=0;j<rows.length;j++) {
            if(rows[j].length()!=rows[0].length()) throw new IllegalArgumentException(rows[j]);
            for(int i=0;i<rows[j].length();i++) {
                char key=rows[j].charAt(i);
                if(key!='.') skin.setRGB(x+i,y+j,palette.get(key));
            }
        }
    }
    private void tile(int x,int y,int w,int h,String... pattern) {
        for (int j=0;j<h;j++) paint(x,y+j,pattern[j%pattern.length].repeat(w/pattern[0].length()));
    }
    void export(String role,String dyes,String[] fringe) throws Exception {
        colors("abcd","925322 c27c32 ebb852 ffe397");
        colors("stuv","ba6942 e59461 f6b880 ffce9a");
        colors("KWIE","272039 f6ffff 0a488e 4acaff");
        colors("gG","c68b31 ffe194");
        colors("01234X",dyes);
        tile(0,0,64,32,"bccdcabc","bcdcbbcc","bccbbcdc","cbbccdcc");
        paint(16,16,
            "bcccdccbbccdcccb",
            "ccdccbtuutbccdcc",
            "cdcbtuvvvvutbcdc",
            "ccbtuuvvvvuutbcc",
            "cbuuvvvvvvvvuubc",
            "ctuabbbvvbbbau tc".replace(" ",""),
            "buaaaattvtaaaaub",
            "tuKKKKuvvuKKKKut",
            "tuWWIIuvvuIIWWut",
            "tuWWEIuvvuIEWWut",
            "ctuuuvuvvuvuuutc",
            "cbuuvvuttuvvuubc",
            "cbtuuvvvvvvuutbc",
            "dbtuuvssssvuutbd",
            "cbttuuuvvuuuttbc",
            "cbastuuuuuut sabc".replace(" ",""));
        paint(80,16,fringe);
        paint(80,22,"b..............b","c..............c","c..............c",
            "G..............G","X..............X","b..............b","c..............c",
            "c..............c","d..............d","c..............c");
        tile(0,32,112,32,"01122210");
        tile(0,54,32,10,"00011000");
        tile(0,54,32,2,"gGGggGGg","0gGggGg0");
        tile(0,62,32,2,"KKKKKKKK");
        tile(80,40,32,6,"ggGGGGgg","gGGggGGg","Ggg22ggG","gg2112gg","g210012g","21000012");
        tile(80,53,32,11,"11122111","ggGGGGgg","022XX220","ggGGGGgg","00011000",
            "stuuuuut","stuvvuut","stuvvuut","stuuuuut","sttuttut","tttttttt");
        tile(32,54,48,3,"gGgg","0000","gGgg");
        paint(40,40,
            "g1223333333321Gg",
            "1g23444444432Gg1",
            "12g233333332Gg21",
            "122g2233332Gg321",
            "1222g22GG2Gg3321",
            "01222gGWWGg33210",
            "01222GWXXWG33210",
            "0122GWXXWXXG3210",
            "01222GWXXWG33210",
            "01223gGWWG333210",
            "0123Gg2GG2333210",
            "012Gg23333332210",
            "01Gg223333322110",
            "0Gg1222333222110",
            "gGggggGGGGggggGg",
            "000000GXXG000000",
            "gGggggGGGGggggGg",
            "0122233gg3322210",
            "012233g11g332210",
            "01233g1111g33210",
            "0123g110011g3210",
            "012g11000011g210",
            "01g1100000011g10",
            "0g110000000011g0");
        paint(64,40,
            "bccdcbbcdcbcdccb","bcdccbccdcbccbcb","bccbcbbcdcbdcccb","bcdcbbccbcbdccbb",
            "bccbcbcdcbbccdb1","1cbbcbccbcbdccb1","1cb1bccbcbccbc11","11b1bccbdbbc1b11",
            "11111cb1cbc11111","11111cb11bc11111","111111b11b111111");
        File out=new File("src/main/resources/assets/agartha/textures/entity/"+role+".png");
        ImageIO.write(skin,"png",out);
        face(-8,0,16,16,16,16,false);
        face(-8,0,80,16,16,16,false);
        face(-8,16,40,40,16,24,false);
        face(-16,16,88,40,8,24,false);
        face(8,16,88,40,8,24,true);
        face(-8,40,8,40,8,24,false);
        face(0,40,8,40,8,24,true);
        slot++;
    }
    public static void main(String[] args) throws Exception {
        var g=sheet.createGraphics();
        g.setColor(new java.awt.Color(0x15233c));
        g.fillRect(0,0,864,576);
        g.dispose();
        new ResidentArt().export("guide","09183e 102a70 144bad 097ac1 44bffc 26ccff",
            new String[]{"cccdcdccbccdcdcc","cdcdccbb..bccdcc","ccdccb.....bbcdc","cdccb.......bbcc","ccb...........bc","cb............bc"});
        new ResidentArt().export("healer","0e3041 0d516d 107b92 40bcba 96efe2 3affad",
            new String[]{"ccdccb....bccdcc","cdcb........bcdc","ccgGGggXXggGGgcc","cb.....GG.....bc","cb............bc","c..............c"});
        new ResidentArt().export("seer","200f43 282367 413996 6648c1 9d81ff ff54dc",
            new String[]{"ccccdcb..bcdcccc","cdccbb....bbccdc","cGGgg..GG..ggGGc","cb..ggGXXGgg..bc","c......GG......c","b..............b"});
        ImageIO.write(sheet,"png",new File("build/qa/residents.png"));
    }
}
