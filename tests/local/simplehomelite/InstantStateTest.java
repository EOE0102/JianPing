package local.simplehomelite;
public final class InstantStateTest {
    private static int count;
    static void ok(boolean b){if(!b)throw new AssertionError("instant "+count);count++;}
    static InstantState start(int pins){
        InstantState s=new InstantState(pins,1000);
        ok(s.focus(1038));ok(s.paint(1090));ok(s.ready());return s;
    }
    public static void main(String[] a){
        for(int i=0;i<4;i++){
            InstantState s=new InstantState(3,1000);
            if((i&1)>0)s.focus(1020);
            if((i&2)>0)s.paint(1028);
            ok(s.due(2250)==InstantState.WAIT);
            ok(s.due(2350)==(i==3?InstantState.WAIT:InstantState.FALLBACK));
            ok(s.close());ok(!s.close());
            ok(s.due(8000)==InstantState.WAIT);
            ok(s.choose(false)==InstantState.WAIT);
        }
        for(int n=0;n<=6;n++){
            for(int i=0;i<n+6;i++){
                InstantState s=start(n);s.nav.go(Nav.HOME,i);
                ok(!s.paint(3000)&&!s.focus(2000));
                ok(s.detail().contains("90 毫秒")&&s.detail().contains("38 毫秒"));
                int action=s.choose(false);
                if(i<n)ok(action==InstantState.PIN);
                else if(i==n+3)ok(action==InstantState.SETTINGS);
                else if(i==n+4)ok(action==InstantState.SHARP);
                else {
                    ok(action==InstantState.CHOSEN);
                    ok(s.page()==(i==n+5?Nav.DISPLAY:new int[]{Nav.PREFS,Nav.ALL,Nav.EDIT}[i-n]));
                    ok(s.position()==0&&!s.selected().isEmpty());
                }
                ok(s.close());ok(s.due(6150)==InstantState.WAIT);
            }
        }
        InstantState s=start(3);s.move(1,0,1750);
        s.viewLake(1800);ok(s.page()==Nav.GALLERY&&s.position()==1);
        ok(s.choose(false)==InstantState.CHOSEN&&s.page()==Nav.GALLERY);
        s.move(0,0,1900);
        ok(s.position()==1&&s.page()==Nav.HOME);
        ok(s.due(6149)==InstantState.WAIT);ok(s.due(6150)==InstantState.ENTER);
        ok(s.due(6151)==InstantState.WAIT);ok(s.choose(false)==InstantState.WAIT);
        ok(s.transferring());
        s.hold(22,false);s.hold(23,true);s.hold(21,false);
        ok(s.take(6200)==22&&s.take(6200)==23&&s.take(6200)==-1);
        InstantState expired=start(3);expired.due(6150);expired.hold(23,true);
        ok(expired.take(8200)==-1);
        InstantState closed=start(3);closed.due(6150);closed.hold(22,false);
        closed.close();closed.hold(23,true);ok(closed.take(6180)==22&&closed.take(6180)==-1);
        ok(s.due(8200)==InstantState.CLOSE);
        s=start(3);ok(s.choose(true)==InstantState.CHOSEN);
        ok(s.page()==Nav.BRIDGE);ok(s.selected().equals("主页与开机"));
        s.move(1,0,6100);ok(s.page()==Nav.HOME&&s.position()==1);
        ok(s.due(6150)==InstantState.WAIT);ok(s.due(6430)==InstantState.ENTER);
        s=start(3);ok(s.due(22000)==InstantState.CLOSE);
        s=start(3);s.move(1,0,1450);s.move(1,0,1480);
        ok(s.position()==2);ok(s.choose(false)==InstantState.PIN);
        ok(s.close());ok(s.due(6200)==InstantState.WAIT);
        Timing t=new Timing(ReturnRule.KEY,1000,6150);t.instant=true;
        ok(t.arrive(6168));ok(t.draw(6190));ok(t.summary().contains("5190"));
        System.out.println("InstantStateTest PASS: "+count+" checks");
    }
}
