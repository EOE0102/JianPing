package local.simplehomelite;

/** A date indicator, independent of weather, moonrise or the gallery's fixed full moon. */
final class MoonMark {
    static final int RIM=0xcce6edf2,SHADE=0xff21394e,LIGHT=0xffffefbd;
    private static final int N=24;
    final float[] lit=new float[(N+1)*4];
    int step=-1;
    boolean valid;

    void update(long millis){
        valid=Weather.trusted(millis);
        if(valid)shape(Sky.at(millis).phase);
    }

    void shape(double phase){
        int s=(int)Math.round(phase*720)%720;
        if(step==s)return;
        step=s;
        double k=Math.cos(s*Math.PI/360),sign=s<=360?1:-1;
        for(int i=0;i<=N;i++){
            double a=Math.PI*i/N;
            float x=(float)(sign*12.3*Math.sin(a)),y=(float)(-12.3*Math.cos(a));
            int left=i*2,right=lit.length-2-left;
            lit[left]=x;lit[right]=(float)(x*k);
            lit[left+1]=lit[right+1]=y;
        }
    }
}
