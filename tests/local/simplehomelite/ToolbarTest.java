package local.simplehomelite;

/** Positions, handover and focus must not depend on the default five-button order. */
public final class ToolbarTest {
    private static int checks;
    private static void ok(boolean value){if(!value)throw new AssertionError("toolbar "+checks);checks++;}
    private static final class Labels implements Screen.Ink {
        int labels,selected;
        String active;
        public void text(String s,int x,int y,int z,int color,boolean bold){
            if(y!=643)return;
            ok(x>=64&&x+width(s,z,bold)<=1216);
            labels++;
            if(bold){selected++;active=s;}
        }
        public float width(String s,int z,boolean b){return s.length()*z;}
        public void box(int x,int y,int w,int h,int r,int argb){}
        public void icon(String p,int x,int y,int side){}
        public void moon(int x,int y,MoonMark mark){}
        public void line(int a,int b,int c,int d,int t,int col){}
    }
    private static void paint(Toolbar.Strip strip){
        Labels ink=new Labels();
        Nav nav=new Nav();
        nav.sizes(0,0);nav.replace(strip);
        Screen screen=new Screen(ink,new Shelf(),nav);
        for(int pass=0;pass<=1;pass++){
            screen.instantPanel=pass==1;
            for(int column=0;column<Math.max(1,strip.count);column++){
                ink.selected=ink.labels=0;ink.active=null;
                nav.go(Nav.HOME,column);
                screen.draw();
                ok(ink.labels==strip.count);
                if(strip.count==0)ok(ink.selected==0);
                else ok(ink.selected==1&&Toolbar.NAMES[nav.action()].equals(ink.active));
            }
        }
    }
    public static void main(String[] args){
        Toolbar t=new Toolbar();
        String initial=t.encode();
        ok(initial.equals("012345111112"));
        for(String bad:new String[]{null,"","0123451111111","001234111111","012345222222","012346111112","01234511111A"})
            ok(initial.equals(Toolbar.parse(bad).encode()));
        ok(t.visible(false).count==5&&t.visible(true).count==6);
        int row=Toolbar.ATLAS;
        for(int n=0;n<4;n++)row=t.edit(row,-1,true);
        ok(row==1&&t.order[1]==Toolbar.ATLAS);
        ok(t.visible(true).id(1)==Toolbar.ATLAS&&t.visible(false).id(1)==Toolbar.PINS);
        ok(t.edit(1,1,false)==1&&t.mode[Toolbar.ATLAS]==Toolbar.HIDE);
        ok(t.visible(true).column(Toolbar.ATLAS)<0);
        t.edit(1,1,false);
        ok(t.visible(false).column(Toolbar.ATLAS)==1);
        t.edit(1,1,false);
        ok(t.mode[Toolbar.ATLAS]==Toolbar.FESTIVAL);
        for(int mask=0;mask<32;mask++)for(int mode=0;mode<=2;mode++){
            for(int i=0;i<5;i++)t.mode[i]=mask>>i&1;
            t.mode[Toolbar.ATLAS]=mode;
            // Mix order independently of visibility.
            t.edit((mask+mode)%5,1,true);
            Toolbar copy=Toolbar.parse(t.encode());
            ok(copy.encode().equals(t.encode()));
            for(int day=0;day<=1;day++){
                boolean special=day==1;
                Toolbar.Strip strip=copy.visible(special);
                int expected=Integer.bitCount(mask)+(mode==1||mode==2&&special?1:0);
                ok(strip.count==expected);
                paint(strip);
                ok(strip.hit(strip.left()-1)==-1&&strip.hit(strip.left()+strip.step()*expected)==-1);
                for(int pins=0;pins<=6;pins++){
                    InstantState instant=new InstantState(pins,1000);
                    Nav n=instant.nav;
                    n.replace(strip);n.go(Nav.HOME,0);
                    ok(n.count()==expected+pins);
                    if(expected==0){
                        ok(n.reveal(strip));
                        n.move(0,1);ok(n.pos==0);
                        instant.editBar(1001);
                        ok(instant.page()==Nav.TOOLBAR);
                        ok(instant.choose(false)==InstantState.CHOSEN);
                        ok(instant.choose(true)==InstantState.CHOSEN&&instant.page()==Nav.SETTINGS);
                        continue;
                    }
                    if(pins>0){n.go(Nav.HOME,pins-1);ok(!n.reveal(strip));}
                    ok(n.inBar()&&n.reveal(copy.visible(!special))&&n.strip==strip);
                    for(int i=0;i<strip.count;i++){
                        int id=strip.id(i);
                        int x=strip.left()+i*strip.step();
                        ok(strip.hit(x)==i&&strip.hit(x+strip.step()-1)==i&&strip.column(id)==i);
                        ok(n.action()==id&&n.pos==pins+i);
                        int action=instant.choose(false);
                        switch(id){
                            case Toolbar.SYSTEM:ok(action==InstantState.SETTINGS);break;
                            case Toolbar.ORIGINAL:ok(action==InstantState.SHARP);break;
                            default:
                                int target=id==Toolbar.APPS?Nav.ALL:id==Toolbar.PINS?Nav.EDIT:id==Toolbar.PREFS?Nav.SETTINGS:Nav.ATLAS;
                                ok(action==InstantState.CHOSEN&&instant.page()==target);
                                ok(instant.selected().equals(Toolbar.NAMES[id]));
                        }
                        instant.move(1,0,1200);
                    }
                    ok(n.pos==n.count()-1);
                    n.move(0,-1);
                    if(pins>0)ok(n.pos==pins-1);
                }
            }
        }
        Toolbar config=new Toolbar();
        for(int i=5;i>1;i--)config.edit(i,-1,true);
        Nav n=new Nav();n.sizes(3,0);n.go(Nav.HOME,2);n.move(0,1);
        n.replace(config.visible(true));n.move(1,0);
        ok(n.action()==Toolbar.ATLAS);
        n.replace(config.visible(false));ok(n.action()==Toolbar.PINS);
        n.replace(config.visible(true));ok(n.action()==Toolbar.PINS&&n.pos==5);
        n.replace(Toolbar.parse("012345000000").visible(true));
        ok(n.pos==2&&!n.inBar()&&n.reveal(n.strip));
        n.sizes(0,0);ok(!n.reveal(config.visible(true))&&n.inBar());
        System.out.println("ToolbarTest PASS: "+checks+" checks");
    }
}
