package local.simplehomelite;

final class Nav {
    static final int HOME=0, ALL=1, EDIT=2, PICK=3, PREFS=4, CONFIRM=5, BRIDGE=6, DISPLAY=7, GALLERY=8, SETTINGS=9, LICENSE=10, EXIT=11, ATLAS=12, TOOLBAR=13;
    int page,pos,favorites,apps,anchor,displayCount=5;
    Toolbar.Strip strip=new Toolbar().visible(false);
    boolean inBar(){return page==HOME&&pos>=favorites&&strip.count>0;}
    /** True opens the editor. A visible strip is never replaced beneath the cursor. */
    boolean reveal(Toolbar.Strip next){
        if(page!=HOME)return false;
        if(inBar())return true;
        replace(next);
        if(strip.count==0)return true;
        if(favorites>0)move(0,1);
        return false;
    }
    int action(){return strip.id(pos-favorites);}
    int positionOf(int id,int fallbackColumn){
        int column=strip.column(id);
        if(column>=0)return favorites+column;
        if(strip.count>0)return favorites+Math.min(strip.count-1,Math.max(0,fallbackColumn));
        return Math.max(0,Math.min(favorites-1,anchor));
    }
    int remap(Toolbar.Strip old,int previous){
        if(previous<favorites)return previous;
        int column=previous-favorites;
        return positionOf(old.id(column),column);
    }
    void replace(Toolbar.Strip next){
        Toolbar.Strip old=strip;
        strip=next;
        if(page==HOME)pos=remap(old,pos);
        clamp();
    }
    void sizes(int favs,int number){
        favorites=Math.max(0,Math.min(6,favs));apps=Math.max(0,number);clamp();
    }
    void go(int which,int position){page=which;pos=position;clamp();}
    void clamp(){pos=Math.max(0,Math.min(pos,count()-1));}
    int count(){
        switch(page){
            case HOME:return favorites+strip.count;
            case SETTINGS:return 5;
            case LICENSE:return 3;
            case EXIT:return 2;
            case DISPLAY:return displayCount;
            case GALLERY:return 2;
            case ALL:return apps;
            case EDIT:return 6;
            case PICK:return apps+1;
            case PREFS:return 5;
            case BRIDGE:return 6;
            case CONFIRM:return 2;
            default:return 0;
        }
    }
    int start(){return (page==ALL||page==PICK)?pos/6*6:0;}
    void move(int dx,int dy){
        if(page==HOME) {
            boolean top=pos<favorites;
            if(top && dy>0&&strip.count>0){anchor=pos;pos=favorites;}
            else if(!top && dy<0 && favorites>0)pos=Math.min(favorites-1,anchor);
            else if(dx!=0){
                int lo=top?0:favorites,hi=top?favorites-1:count()-1;
                pos=Math.max(lo,Math.min(hi,pos+dx));
            }
        }else if(page==EDIT || page==CONFIRM || page==EXIT)pos+=dx;
        else if(page==SETTINGS || page==LICENSE || page==PREFS || page==BRIDGE || page==DISPLAY)pos+=dy;
        else if(page==GALLERY && dy!=0)pos=1-pos;
        else pos+=dy+dx*6;
        clamp();
    }
}
