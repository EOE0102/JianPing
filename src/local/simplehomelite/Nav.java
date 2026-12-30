package local.simplehomelite;

final class Nav {
    static final int HOME=0, ALL=1, EDIT=2, PICK=3, PREFS=4, CONFIRM=5, BRIDGE=6, DISPLAY=7, GALLERY=8;
    int page,pos,favorites,apps;
    void sizes(int favs,int number){
        favorites=Math.max(0,Math.min(6,favs));apps=Math.max(0,number);clamp();
    }
    void go(int which,int position){page=which;pos=position;clamp();}
    void clamp(){pos=Math.max(0,Math.min(pos,count()-1));}
    int count(){
        switch(page){
            case HOME:return favorites+6;
            case DISPLAY:return 5;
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
            if(top && dy>0) pos=favorites+Math.min(pos,4);
            else if(!top && dy<0 && favorites>0)pos=Math.min(favorites-1,pos-favorites);
            else if(dx!=0){
                int lo=top?0:favorites,hi=top?favorites-1:favorites+5;
                pos=Math.max(lo,Math.min(hi,pos+dx));
            }
        }else if(page==EDIT || page==CONFIRM)pos+=dx;
        else if(page==PREFS || page==BRIDGE || page==DISPLAY)pos+=dy;
        else if(page==GALLERY && dy!=0)pos=1-pos;
        else pos+=dy+dx*6;
        clamp();
    }
}
