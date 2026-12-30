package local.simplehomelite;

public final class ReturnRuleTest {
    private static int checks;
    private static void ok(boolean value){
        if(!value)throw new AssertionError("bridge check "+(checks+1));
        checks++;
    }
    public static void main(String[] args){
        for(int i=0;i<8;i++){
            boolean key=(i&1)!=0, boot=(i&2)!=0, awake=(i&4)!=0;
            ReturnRule r=new ReturnRule();
            ok(r.boot(boot)==boot);
            ok(!r.boot(true));
            ok(r.take(key,boot,awake)==(boot&&awake?ReturnRule.BOOT:ReturnRule.IDLE));
            ok(r.take(true,true,true)==ReturnRule.IDLE);
            for(String reason:new String[]{null,"","lock","recentapps","globalactions","home","HomeKey","assist","dream"})
                ok(!r.home(key,reason,2000));
            ok(r.home(key,"homekey",3000)==key);
            ok(r.take(key,boot,awake)==(key&&awake?ReturnRule.KEY:ReturnRule.IDLE));
            ok(r.take(true,true,true)==ReturnRule.IDLE);
        }
        ReturnRule r=new ReturnRule();
        ok(r.boot(true));ok(r.home(true,"homekey",100));ok(!r.home(true,"homekey",500));
        ok(r.take(true,true,true)==ReturnRule.KEY);ok(r.take(true,true,true)==ReturnRule.IDLE);
        ok(r.home(true,"homekey",1020));r.cancel();ok(r.take(true,true,true)==ReturnRule.IDLE);
        ok(r.home(true,"homekey",2010));ok(r.take(false,true,true)==ReturnRule.IDLE);
        r=new ReturnRule();ok(r.boot(true));ok(r.take(true,false,true)==ReturnRule.IDLE);
        r=new ReturnRule();ok(r.boot(true));r.cancel();ok(r.take(true,true,true)==ReturnRule.IDLE);
        r=new ReturnRule();ok(r.home(true,"homekey",100));ok(!r.boot(true));
        int seconds=3;
        for(int expected:new int[]{6,10,0,1,3}){seconds=ReturnRule.next(seconds);ok(seconds==expected);}
        ok(ReturnRule.seconds(-5)==6&&ReturnRule.seconds(3000)==6);
        r=new ReturnRule();ok(!r.waiting());r.waitForLight(1);ok(!r.waiting());
        ok(r.boot(true));r.waitForLight(2000);ok(r.waiting()&&r.mayResume(2001));
        r.waitForLight(10000);ok(!r.mayResume(22000));
        r.cancel();ok(!r.bootPending()&&!r.waiting());
        r=new ReturnRule();r.boot(true);r.waitForLight(4000);
        ok(r.home(true,"homekey",4050));ok(!r.mayResume(4100));
        ok(r.take(true,true,true)==ReturnRule.KEY);ok(r.take(true,true,true)==ReturnRule.IDLE);
        r=new ReturnRule();r.boot(true);r.waitForLight(4000);ok(r.mayResume(5000));
        ok(r.take(false,true,true)==ReturnRule.BOOT);
        ok(!r.waiting()&&r.take(true,true,true)==ReturnRule.IDLE);
        Timing t=new Timing(ReturnRule.KEY,100,114);
        ok(!t.draw(112));ok(!t.arrive(110));ok(t.arrive(4824));ok(!t.arrive(4830));
        ok(t.draw(4944));ok(!t.draw(4950));ok(!t.earlyExit(5000));
        ok(t.summary().equals("发出 14 毫秒 · 到达 4710 毫秒 · 绘制 120 毫秒"));
        t=new Timing(ReturnRule.BOOT,2000,8000);ok(!t.earlyExit(8000));
        ok(t.arrive(8100)&&t.draw(8250));ok(t.earlyExit(8600));ok(!t.earlyExit(8800));
        ok(t.summary().contains("随后离开"));
        t=new Timing(ReturnRule.BOOT,3000,3000);t.arrive(3050);t.draw(3150);
        ok(!t.earlyExit(17000));ok(!t.summary().contains("随后离开"));
        System.out.println("ReturnRuleTest PASS: "+checks+" checks");
    }
}
