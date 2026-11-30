package dev.montana.knife;

/** Процедурные модели ножей (собственные, не из игр): керамбит, бабочка, штык M9. Лезвие вдоль +Y, рукоять вниз. */
public final class KnifeModels {
    private KnifeModels() {}

    private static int rgb(int c) { return 0xFF000000 | c; }

    private static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static int shade(int c, float k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int bladeColor(Skin s, float t, int i) {
        int c = lerp(rgb(s.b0()), rgb(s.b1()), t);
        if (s.pattern() == 1 && (i / 2) % 2 == 0) c = shade(c, 0.72f);
        if (s.pattern() == 2) c = shade(c, 0.82f + 0.2f * (float) Math.sin(t * 15f + 1f));
        return c;
    }

    public static Mesh build(int model, Skin s) {
        switch (model) {
            case 1: return butterfly(s);
            case 2: return m9(s);
            case 3: return straight(s, false);
            case 4: return straight(s, true);
            case 5: return candyCane(s);
            case 6: return iceSword(s);
            case 7: return giftHammer(s);
            case 8: return snowflakeStaff(s);
            default: return karambit(s);
        }
    }

    private static Mesh iceSword(Skin s){
        Mesh m=new Mesh();int bright=rgb(s.b0()),dark=rgb(s.b1()),gold=rgb(s.accent());
        float[][] spine={{-.045f,.015f},{-.06f,.10f},{-.055f,.23f},{-.038f,.38f},{0,.51f}};
        float[][] edge={{.045f,.015f},{.06f,.10f},{.055f,.23f},{.038f,.38f},{0,.51f}};
        int[] sc={dark,dark,dark,bright,bright},ec={bright,bright,bright,bright,bright};m.blade(spine,edge,.016f,sc,ec);
        m.box(0,-.013f,0,.112f,.017f,.027f,dark,gold);m.box(0,-.13f,0,.024f,.10f,.023f,rgb(s.h1()),rgb(s.h0()));
        for(int i=0;i<5;i++)m.box(0,-.05f-i*.035f,0,.026f,.006f,.025f,dark,bright);
        m.box(0,-.25f,0,.034f,.027f,.03f,dark,gold);return m;
    }
    private static Mesh giftHammer(Skin s){
        Mesh m=new Mesh();int red=rgb(s.b1()),ribbon=rgb(s.accent());
        m.box(0,-.06f,0,.025f,.21f,.025f,rgb(s.h1()),rgb(s.h0()));
        for(int i=0;i<5;i++)m.box(0,-.22f+i*.035f,0,.027f,.008f,.027f,red,ribbon);
        m.box(0,.24f,0,.17f,.115f,.105f,red,rgb(s.b0()));
        m.box(0,.24f,0,.028f,.118f,.108f,ribbon,ribbon);m.box(0,.24f,0,.173f,.025f,.108f,ribbon,ribbon);
        m.box(-.047f,.378f,0,.04f,.022f,.035f,red,ribbon);m.box(.047f,.378f,0,.04f,.022f,.035f,red,ribbon);return m;
    }
    private static Mesh snowflakeStaff(Skin s){
        Mesh m=new Mesh();int ice=rgb(s.b0()),dark=rgb(s.b1()),bright=rgb(s.accent());
        m.box(0,.005f,0,.018f,.285f,.018f,rgb(s.h1()),ice);
        for(int i=0;i<7;i++)m.box(0,-.24f+i*.07f,0,.021f,.009f,.021f,dark,bright);
        float cy=.40f;for(int arm=0;arm<6;arm++){
            double a=Math.PI*2*arm/6;for(int step=1;step<=5;step++){float r=step*.028f;m.box((float)Math.cos(a)*r,cy+(float)Math.sin(a)*r,0,.018f,.018f,.018f,dark,ice);}
            for(int sign:new int[]{-1,1}){double branch=a+sign*.85;float bx=(float)Math.cos(a)*.084f,by=cy+(float)Math.sin(a)*.084f;for(int j=1;j<=2;j++)m.box(bx+(float)Math.cos(branch)*j*.022f,by+(float)Math.sin(branch)*j*.022f,0,.014f,.014f,.019f,ice,bright);}
        }m.box(0,cy,0,.035f,.035f,.025f,dark,bright);return m;
    }
    private static Mesh candyCane(Skin s) {
        Mesh m=new Mesh();float step=.025f,r=.023f;
        // Square section and deliberately stepped hook match Minecraft's block geometry.
        for(int i=0;i<19;i++){int c=rgb((i/2)%2==0?s.b0():s.b1());m.box(0,-.22f+i*step,0,r,step*.5f,r,shade(c,.82f),c);}
        float[][] hook={{0,.255f},{.015f,.278f},{.04f,.295f},{.065f,.299f},{.09f,.287f},{.106f,.265f},{.11f,.24f},{.11f,.215f}};
        for(int i=0;i<hook.length;i++){int c=rgb((i/2)%2==0?s.b1():s.b0());m.box(hook[i][0],hook[i][1],0,r,.015f,r,shade(c,.82f),c);}
        return m;
    }

    // ------------------------------------------------------------ керамбит
    private static Mesh karambit(Skin s) {
        Mesh m = new Mesh();
        int n = 30;
        float R = 0.30f, A = 1.52f;
        float[][] sp = new float[n][], ed = new float[n][];
        int[] sc = new int[n], ec = new int[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1), a = A * t;
            float w = 0.075f * (1f - (float) Math.pow(t, 2.3)) + 0.002f;
            sp[i] = new float[]{R - R * (float) Math.cos(a), R * (float) Math.sin(a)};
            ed[i] = new float[]{R - (R - w) * (float) Math.cos(a), (R - w) * (float) Math.sin(a)};
            int c = bladeColor(s, t, i);
            sc[i] = shade(c, 0.75f);
            ec[i] = shade(c, 1.25f);
        }
        m.blade(sp, ed, 0.011f, sc, ec);
        // основание лезвия и рукоять
        m.box(0f, -0.01f, 0f, 0.03f, 0.015f, 0.016f, shade(rgb(s.b0()), 0.5f), shade(rgb(s.b0()), 0.7f));
        m.box(0f, -0.115f, 0f, 0.024f, 0.095f, 0.021f, rgb(s.h1()), rgb(s.h0()));
        for (int i = 0; i < 5; i++) m.box(0f, -0.045f - i * 0.036f, 0f, 0.0265f, 0.006f, 0.0235f, shade(rgb(s.h0()), 1.5f), shade(rgb(s.h0()), 1.9f));
        // Накладки и крепёж подчёркивают форму рукояти с обеих сторон.
        for(int side:new int[]{-1,1}){
            m.box(0,-.12f,side*.022f,.014f,.058f,.001f,shade(rgb(s.h1()),.7f),shade(rgb(s.h0()),1.15f));
            for(int j=0;j<2;j++)m.box(0,-.07f-j*.10f,side*.024f,.003f,.003f,.001f,shade(rgb(s.accent()),.6f),rgb(s.accent()));
        }
        // кольцо для пальца
        // Continuous open finger ring rather than disconnected cubic beads.
        ring(m,0,-.265f,.055f,.009f,.014f,shade(rgb(s.accent()),.65f),rgb(s.accent()));
        return m;
    }

    private static void ring(Mesh m,float cx,float cy,float radius,float width,float depth,int dark,int bright){
        int n=32;for(int i=0;i<n;i++){
            double a=2*Math.PI*i/n,b=2*Math.PI*(i+1)/n;float ca=(float)Math.cos(a),sa=(float)Math.sin(a),cb=(float)Math.cos(b),sb=(float)Math.sin(b);
            float ro=radius+width,ri=radius-width;
            float[] oa={cx+ca*ro,cy+sa*ro,depth},ob={cx+cb*ro,cy+sb*ro,depth},ia={cx+ca*ri,cy+sa*ri,depth},ib={cx+cb*ri,cy+sb*ri,depth};
            float[] oam={oa[0],oa[1],-depth},obm={ob[0],ob[1],-depth},iam={ia[0],ia[1],-depth},ibm={ib[0],ib[1],-depth};
            m.quad(oa,ob,ib,ia,bright,bright,dark,dark,new float[]{cx,cy,-1});m.quad(oam,iam,ibm,obm,bright,dark,dark,bright,new float[]{cx,cy,1});
            m.quad(oa,oam,obm,ob,dark,dark,dark,dark,new float[]{cx,cy,0});m.quad(ia,ib,ibm,iam,dark,dark,dark,dark,new float[]{cx+ca*radius*2,cy+sa*radius*2,0});
        }
    }

    // ------------------------------------------------------------ бабочка
    public record ButterflyParts(Mesh blade,Mesh left,Mesh right) {}
    public static ButterflyParts butterflyParts(Skin s){return new ButterflyParts(butterflyPart(s,0),butterflyPart(s,-1),butterflyPart(s,1));}
    private static Mesh butterfly(Skin s) { return butterflyPart(s,2); }
    // Part 0 is the blade and pivot, -1/+1 are independently hinged handles;
    // part 2 is the unchanged assembled preview.
    private static Mesh butterflyPart(Skin s,int part) {
        Mesh m = new Mesh();
        int n = 24;
        float L = 0.34f;
        float[][] sp = new float[n][], ed = new float[n][];
        int[] sc = new int[n], ec = new int[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);
            float w = t < 0.62f ? 0.05f + 0.022f * t / 0.62f : 0.072f * (1f - (float) Math.pow((t - 0.62f) / 0.38f, 1.7));
            float spineX = t > 0.72f ? -0.02f * (float) Math.pow((t - 0.72f) / 0.28f, 2) : 0f;
            sp[i] = new float[]{spineX, t * L};
            ed[i] = new float[]{spineX - w, t * L};
            int c = bladeColor(s, t, i);
            sc[i] = shade(c, 0.75f);
            ec[i] = shade(c, 1.25f);
        }
        if(part==0||part==2)m.blade(sp, ed, 0.009f, sc, ec);
        // две рукояти по бокам хвостовика
        for (int side = -1; side <= 1; side += 2) {
            if(part!=2&&part!=side)continue;
            m.box(-0.012f, -0.16f, side * 0.03f, 0.024f, 0.16f, 0.015f, rgb(s.h1()), rgb(s.h0()));
            m.box(-0.012f, -0.16f, side * 0.0455f, 0.012f, 0.14f, 0.003f, shade(rgb(s.h0()), 1.6f), shade(rgb(s.h0()), 1.9f));
            // Insets and rivets add definition without borrowed assets.
            m.box(-0.012f,-.15f,side*.049f,.008f,.095f,.0015f,shade(rgb(s.h1()),.65f),shade(rgb(s.h0()),.85f));
            for(int j=0;j<3;j++)m.box(-.012f,-.065f-j*.09f,side*.051f,.004f,.004f,.002f,shade(rgb(s.accent()),.7f),rgb(s.accent()));
        }
        if(part==0||part==2){
            m.box(-0.012f, 0.0f, 0f, 0.03f, 0.012f, 0.045f, shade(rgb(s.accent()), 0.55f), rgb(s.accent()));
            for(int side:new int[]{-1,1})m.box(-.012f,0,side*.046f,.006f,.006f,.002f,shade(rgb(s.accent()),.7f),rgb(s.accent()));
        }
        if(part==2){
            m.box(-0.012f, -0.3f, 0f, 0.028f, 0.012f, 0.045f, shade(rgb(s.accent()), 0.55f), rgb(s.accent()));
            m.box(0.012f, -0.09f, 0f, 0.006f, 0.02f, 0.052f, shade(rgb(s.accent()), 0.4f), shade(rgb(s.accent()), 0.8f));
        }else if(part!=0){
            m.box(-0.012f,-.3f,part*.03f,.028f,.012f,.014f,shade(rgb(s.accent()),.55f),rgb(s.accent()));
            m.box(.012f,-.09f,part*.03f,.006f,.02f,.019f,shade(rgb(s.accent()),.4f),shade(rgb(s.accent()),.8f));
        }
        return m;
    }

    // ------------------------------------------------------------ штык M9
    private static Mesh m9(Skin s) {
        Mesh m = new Mesh();
        int n = 30;
        float L = 0.40f;
        float[][] sp = new float[n][], ed = new float[n][];
        int[] sc = new int[n], ec = new int[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / (n - 1);
            float w = t < 0.62f ? 0.085f : 0.085f * (1f - (float) Math.pow((t - 0.62f) / 0.38f, 1.5));
            float spineX = t > 0.74f ? -0.04f * (float) Math.pow((t - 0.74f) / 0.26f, 1.8) : 0f;
            sp[i] = new float[]{spineX, 0.02f + t * L};
            ed[i] = new float[]{spineX - w, 0.02f + t * L};
            int c = bladeColor(s, t, i);
            sc[i] = shade(c, 0.75f);
            ec[i] = shade(c, 1.25f);
        }
        m.blade(sp, ed, 0.0095f, sc, ec);
        // продольная канавка (долы) тёмной полосой
        m.box(-0.036f, 0.18f, 0f, 0.004f, 0.14f, 0.0105f, shade(rgb(s.b1()), 0.35f), shade(rgb(s.b1()), 0.55f));
        // гарда, рукоять, навершие
        m.box(-0.02f, 0.012f, 0f, 0.07f, 0.014f, 0.024f, shade(rgb(s.accent()), 0.45f), shade(rgb(s.accent()), 0.9f));
        m.box(-0.02f, -0.11f, 0f, 0.025f, 0.11f, 0.02f, rgb(s.h1()), rgb(s.h0()));
        for (int i = 0; i < 6; i++) m.box(-0.02f, -0.02f - i * 0.036f, 0f, 0.0275f, 0.007f, 0.0225f, shade(rgb(s.h0()), 1.6f), shade(rgb(s.h0()), 2.0f));
        m.box(-0.02f, -0.235f, 0f, 0.032f, 0.02f, 0.026f, shade(rgb(s.accent()), 0.5f), rgb(s.accent()));
        for(int side:new int[]{-1,1})m.box(-.02f,-.12f,side*.023f,.012f,.065f,.001f,shade(rgb(s.h1()),.7f),shade(rgb(s.h0()),1.1f));
        for(int side:new int[]{-1,1})for(int j=0;j<2;j++)m.box(-.02f,-.07f-j*.10f,side*.023f,.004f,.004f,.002f,shade(rgb(s.accent()),.5f),rgb(s.accent()));
        // зубцы пилы на обухе
        for (int i = 0; i < 6; i++) m.box(0.006f, 0.12f + i * 0.026f, 0f, 0.008f, 0.007f, 0.0085f, shade(rgb(s.b1()), 0.6f), shade(rgb(s.b0()), 0.9f));
        return m;
    }
    /** Two distinct silhouettes; geometry and palette are original. */
    private static Mesh straight(Skin s, boolean slim) {
        Mesh m=new Mesh();int n=28;float length=slim?.39f:.33f, width=slim?.038f:.095f;
        float[][] sp=new float[n][],ed=new float[n][];int[] sc=new int[n],ec=new int[n];
        for(int i=0;i<n;i++) { float t=(float)i/(n-1); float taper=t<.64f?(slim ? .88f+.12f*t/.64f : .82f+.18f*(float)Math.sin(t/.64f*Math.PI/2)):(float)Math.pow((1-t)/.36,slim?1.0:1.5);
            sp[i]=new float[]{0,t*length}; ed[i]=new float[]{-width*taper,t*length};int c=bladeColor(s,t,i);sc[i]=shade(c,.72f);ec[i]=shade(c,1.22f); }
        m.blade(sp,ed,.009f,sc,ec);
        m.box(-width*.25f,-.01f,0,width*.65f,.012f,.026f,shade(rgb(s.accent()),.5f),rgb(s.accent()));
        m.box(-width*.25f,-.115f,0,.023f,.11f,.02f,rgb(s.h1()),rgb(s.h0()));
        for(int i=0;i<4;i++)m.box(-width*.25f,-.04f-i*.045f,0,.025f,.005f,.022f,shade(rgb(s.h0()),1.3f),shade(rgb(s.h0()),1.7f));
        for(int side:new int[]{-1,1}){
            m.box(-width*.25f,-.115f,side*.021f,.014f,.075f,.002f,shade(rgb(s.h1()),.7f),shade(rgb(s.h0()),1.2f));
            for(int j=0;j<2;j++)m.box(-width*.25f,-.065f-j*.10f,side*.0235f,.0035f,.0035f,.0015f,shade(rgb(s.accent()),.6f),rgb(s.accent()));
        }
        m.box(-width*.25f,-.23f,0,.03f,.015f,.025f,shade(rgb(s.accent()),.5f),rgb(s.accent()));return m;
    }
}
