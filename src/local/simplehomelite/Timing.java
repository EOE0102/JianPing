package local.simplehomelite;

/** Durations use elapsedRealtime; a TV wall clock may reset on boot. */
final class Timing {
    final int source;
    final long received, requested;
    long delivered=-1, drawn=-1;
    boolean left,instant;
    int page=Nav.HOME,position;
    InstantState transfer;
    Timing(int source,long received,long requested){
        this.source=source;this.received=received;this.requested=requested;
    }
    boolean arrive(long now){
        if(now<requested||delivered>=0)return false;
        delivered=now;return true;
    }
    boolean draw(long now){
        if(delivered<0||drawn>=0||now<delivered)return false;
        drawn=now;return true;
    }
    boolean earlyExit(long now){
        if(source!=ReturnRule.BOOT||drawn<0||left||now<drawn||now-drawn>12000)return false;
        left=true;return true;
    }
    String summary(){
        if(source==ReturnRule.BOOT){
            long sec=Math.max(0,requested-received)/1000;
            String prefix=sec==0?"已请求":sec+" 秒后请求";
            if(drawn>=0)return prefix+" · 已绘制"+(left?" · 随后离开":"");
            return prefix+(delivered>=0?" · 已到达":" · 未确认到达");
        }
        if(instant){
            String result="完整主页";
            if(delivered<0)return result+"正在打开";
            return result+(drawn>=0?"绘制":"到达")+" · "+((drawn>=0?drawn:delivered)-received)+" 毫秒";
        }
        String s="发出 "+(requested-received)+" 毫秒";
        if(delivered<0)return s+" · 未确认到达";
        s+=" · 到达 "+(delivered-requested)+" 毫秒";
        if(drawn>=0)s+=" · 绘制 "+(drawn-delivered)+" 毫秒";
        return s;
    }
}
