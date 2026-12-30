package local.simplehomelite;
public class MoonMarkTest {
    public static void main(String[] args){
        MoonMark mark=new MoonMark();
        mark.update(0);assert !mark.valid;
        mark.update(1798574400000L);assert mark.valid;
        int left=24,right=mark.lit.length-left-2;
        mark.shape(0);assert mark.lit[left]==mark.lit[right];
        mark.shape(.25);assert mark.lit[left]>12&&Math.abs(mark.lit[right])<.01;
        mark.shape(.5);assert mark.lit[left]-mark.lit[right]>24;
        mark.shape(.75);assert mark.lit[left]<-12&&Math.abs(mark.lit[right])<.01;
        for(int i=0;i<720;i++){
            double p=i/720.;
            mark.shape(p);
            float w=Math.abs(mark.lit[left]-mark.lit[right])/24.6f;
            assert Math.abs(w-(1-Math.cos(p*2*Math.PI))*.5)<.0001;
        }
        mark.update(0);assert !mark.valid;
        System.out.println("MoonMarkTest PASS: all 720 phase steps, time trust, quarter orientation");
    }
}
