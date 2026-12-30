package local.simplehomelite;

/** IDs are permanent actions. A position is valid only within one visible strip. */
final class Toolbar {
    static final int APPS=0, PINS=1, PREFS=2, SYSTEM=3, ORIGINAL=4, ATLAS=5;
    static final int HIDE=0, SHOW=1, FESTIVAL=2;
    static final String[] NAMES={"全部应用","编辑常用","简屏设置","电视设置","打开原桌面","杭州图鉴"};
    static final String[] MODES={"隐藏","显示","仅节日"};
    static final String PREF="toolbar_v1";
    static final int SIZE=NAMES.length;
    final int[] order={APPS,PINS,PREFS,SYSTEM,ORIGINAL,ATLAS};
    final int[] mode={SHOW,SHOW,SHOW,SHOW,SHOW,FESTIVAL};

    // The first half is a permutation. Visibility in the second half is indexed by ID.
    static Toolbar parse(String value){
        Toolbar out=new Toolbar();
        if(value==null||value.length()!=SIZE*2)return out;
        int used=0;
        for(int i=0;i<SIZE;i++){
            int id=value.charAt(i)-'0',m=value.charAt(SIZE+i)-'0';
            if(id<0||id>=SIZE||(used&(1<<id))!=0||m<0||m>(i==ATLAS?FESTIVAL:SHOW))return new Toolbar();
            used|=1<<id;
            out.order[i]=id;
            out.mode[i]=m;
        }
        return out;
    }
    String encode(){
        StringBuilder s=new StringBuilder(SIZE*2);
        for(int id:order)s.append(id);
        for(int m:mode)s.append(m);
        return s.toString();
    }
    int edit(int row,int direction,boolean reorder){
        int id=order[row];
        if(reorder){
            int dest=Math.max(0,Math.min(SIZE-1,row+direction));
            order[row]=order[dest];order[dest]=id;
            return dest;
        }
        int count=id==ATLAS?3:2;
        mode[id]=(mode[id]+count+direction)%count;
        return row;
    }
    Strip visible(boolean festival){return new Strip(this,festival);}

    /** Frozen from opening the row to leaving it, including instant-to-full handover. */
    static final class Strip {
        final int[] items=new int[SIZE];
        final boolean festival;
        final int count;
        Strip(Toolbar choices,boolean special){
            festival=special;
            int n=0;
            for(int id:choices.order)
                if(choices.mode[id]==SHOW||special&&choices.mode[id]==FESTIVAL)items[n++]=id;
            count=n;
        }
        int id(int column){return column>=0&&column<count?items[column]:-1;}
        int column(int id){
            for(int i=0;i<count;i++)if(items[i]==id)return i;
            return -1;
        }
        // At 720p even six buttons fit on one line without shrinking the text.
        int step(){return count>5?182:188;}
        int left(){return 640-count*step()/2;}
        int hit(float x){return x<left()||x>=left()+step()*count?-1:(int)((x-left())/step());}
    }
}
