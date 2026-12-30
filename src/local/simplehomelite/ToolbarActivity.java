package local.simplehomelite;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

/** Edits a private draft. No partial setting can escape to either Home surface. */
public final class ToolbarActivity extends Activity {
    static final int REQUEST=7012;
    static void open(Activity host){
        host.startActivityForResult(new Intent(host,ToolbarActivity.class),REQUEST);
    }
    static Toolbar.Strip load(Context context,boolean evaluateDate){
        Toolbar t=Toolbar.parse(BridgeService.prefs(context).getString(Toolbar.PREF,null));
        if(t.mode[Toolbar.ATLAS]==Toolbar.HIDE)return t.visible(false);
        if(!evaluateDate){
            Toolbar.Strip ordinary=t.visible(false);
            if(ordinary.count>0)return ordinary;
        }
        // If the atlas is the only possible entry, the collapsed hint must
        // distinguish opening a holiday strip from entering its editor.
        return t.visible(FestivalUI.showAtlas(context));
    }
    private SharedPreferences prefs;
    private String original;
    private Toolbar draft;
    private boolean sorting,holiday;
    private int row=1,command;
    private static final int COMMANDS=Toolbar.SIZE+1;
    private Editor editor;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        prefs=BridgeService.prefs(this);
        original=Toolbar.parse(prefs.getString(Toolbar.PREF,null)).encode();
        draft=Toolbar.parse(state==null?original:state.getString("draft"));
        if(state!=null){
            sorting=state.getBoolean("sorting");
            row=state.getInt("row");command=state.getInt("command");
        }
        holiday=FestivalUI.showAtlas(this);
        editor=new Editor();
        setContentView(editor);
        editor.requestFocus();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        out.putString("draft",draft.encode());out.putBoolean("sorting",sorting);
        out.putInt("row",row);out.putInt("command",command);
    }
    private void confirm(){
        if(row==0){sorting=!sorting;row=1;}
        else if(row==COMMANDS&&command==1){draft=new Toolbar();command=0;sorting=false;}
        else{
            boolean settings=row==COMMANDS&&command==2;
            if(!original.equals(draft.encode()))prefs.edit().putString(Toolbar.PREF,draft.encode()).apply();
            setResult(settings?RESULT_FIRST_USER:RESULT_OK);
            finish();
        }
    }
    private void adjust(int delta){
        if(row==0)sorting=delta>0;
        else if(row==COMMANDS)command=Math.max(0,Math.min(2,command+delta));
        else row=1+draft.edit(row-1,delta,sorting);
    }
    @Override public boolean onKeyDown(int key,KeyEvent event){
        boolean first=event.getRepeatCount()==0;
        switch(key){
            case KeyEvent.KEYCODE_DPAD_UP:if(first)row=Math.max(0,row-1);break;
            case KeyEvent.KEYCODE_DPAD_DOWN:if(first)row=Math.min(COMMANDS,row+1);break;
            case KeyEvent.KEYCODE_DPAD_LEFT:if(first)adjust(-1);break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:if(first)adjust(1);break;
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if(first)confirm();break;
            case KeyEvent.KEYCODE_MENU:
                if(first){sorting=!sorting;if(row==0||row==COMMANDS)row=1;}
                break;
            case KeyEvent.KEYCODE_ESCAPE:if(first)finish();break;
            default:return super.onKeyDown(key,event);
        }
        editor.invalidate();return true;
    }

    private final class Editor extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        private final RectF rect=new RectF();
        private final int night=0xff091f30,panel=0xff102e41,muted=0xffaac7cd,light=0xffffecc8,
                water=0xff83d5cb,white=0xfff1f7f8;
        private float scale,dx,dy;
        Editor(){super(ToolbarActivity.this);setFocusableInTouchMode(true);}
        private void label(Canvas c,String value,int x,int y,int size,int tint,boolean strong){
            p.setColor(tint);p.setTextSize(size);p.setFakeBoldText(strong);c.drawText(value,x,y,p);
        }
        private void card(Canvas c,int x,int y,int w,int h,int color){
            p.setColor(color);rect.set(x,y,x+w,y+h);c.drawRoundRect(rect,13,13,p);
        }
        @Override protected void onDraw(Canvas c){
            c.drawColor(night);c.save();
            scale=Math.min(getWidth()/1280f,getHeight()/720f);
            dx=(getWidth()-1280*scale)/2;dy=(getHeight()-720*scale)/2;
            c.translate(dx,dy);c.scale(scale,scale);
            boolean dirty=!original.equals(draft.encode());
            label(c,"快捷栏",72,73,36,light,true);
            label(c,dirty?"预览中，尚未保存":"桌面外观",213,71,21,dirty?water:muted,false);
            label(c,"返回放弃更改",1060,71,21,muted,false);
            int active=(row>0&&row<COMMANDS)?draft.order[row-1]:-1;
            Toolbar.Strip strip=draft.visible(holiday);
            card(c,72,99,1136,83,panel);
            if(strip.count==0)label(c,"快捷栏已隐藏，在主页按 ↓ 即可再次编辑",397,149,23,light,true);
            for(int i=0;i<strip.count;i++){
                int id=strip.id(i),x=strip.left()+i*strip.step(),w=strip.step()-6;
                if(id==active)card(c,x,110,w,61,0xff205361);
                String name=Toolbar.NAMES[id];
                label(c,name,x+(w-name.length()*23)/2,149,23,id==active?light:white,true);
            }
            for(int i=0;i<=Toolbar.SIZE;i++){
                int y=204+i*53;boolean on=row==i;
                if(on||i==0)card(c,72,y,673,50,on?light:panel);
                int fg=on?night:white;
                if(i==0){
                    label(c,"编辑方式",97,y+33,22,fg,true);
                    label(c,sorting?"‹  调整顺序  ›":"‹  显示方式  ›",548,y+33,21,on?night:water,true);
                }else{
                    int id=draft.order[i-1];
                    label(c,"0"+i,96,y+33,18,on?night:muted,false);
                    label(c,Toolbar.NAMES[id],144,y+33,22,fg,on);
                    String value=sorting?"位置 "+i:Toolbar.MODES[draft.mode[id]];
                    label(c,on?"‹  "+value+"  ›":value,on?548:572,y+33,21,on?night:muted,on);
                }
            }
            card(c,771,204,437,365,panel);
            label(c,sorting?"调整顺序":"显示方式",797,251,27,light,true);
            label(c,"上下选择入口",797,297,21,white,false);
            label(c,sorting?"左右移动这个入口":"左右切换显示或隐藏",797,331,21,white,false);
            label(c,"在首行切换编辑方式",797,365,21,white,false);
            int m=draft.mode[Toolbar.ATLAS];
            label(c,m==Toolbar.FESTIVAL?"图鉴仅在有故事的节日出现":m==Toolbar.HIDE?"图鉴仍可从彩蛋管理打开":"图鉴常驻，节日不重复添加",797,421,20,muted,false);
            label(c,strip.count==0?"主页按 ↓ 恢复编辑":"快捷栏中再按 ↓ 可编辑",797,483,22,water,true);
            label(c,draft.mode[Toolbar.PREFS]==Toolbar.HIDE||strip.count==0?"也能在下方打开简屏设置":"菜单键仍可直达简屏设置",797,522,20,muted,false);
            for(int i=0;i<3;i++){
                boolean on=row==COMMANDS&&command==i;
                int x=72+382*i;
                card(c,x,588,372,62,on?light:panel);
                String name=i==0?"保存并返回":i==1?"恢复本栏默认":dirty?"保存并打开设置":"打开简屏设置";
                label(c,name,x+(372-name.length()*22)/2,627,22,on?night:white,on);
            }
            label(c,row==COMMANDS?"左右选择     确定执行     恢复默认后请保存":row==0?
                "左右切换     确定切换并进入列表":"确定保存并返回     菜单键切换编辑方式",74,684,19,muted,false);
            c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getAction()!=MotionEvent.ACTION_UP||scale<=0)return true;
            float x=(e.getX()-dx)/scale,y=(e.getY()-dy)/scale;
            if(y>=204&&y<575&&x>=72&&x<=745){
                row=(int)((y-204)/53);
                if(row==0)sorting=!sorting;
                else if(x>=484)adjust(x>=620?1:-1);
            }else if(y>=588&&y<650&&x>=72&&x<1208){
                command=(int)((x-72)/382);row=COMMANDS;confirm();
            }else if(x>=1040&&y<=95)finish();
            invalidate();return true;
        }
    }
}
