package local.simplehomelite;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import java.util.Arrays;

/** Identical geometry and artwork for both surfaces. */
abstract class CanvasPanel extends View implements Screen.Ink,Screen.Outline {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG|Paint.FILTER_BITMAP_FLAG);
    final RectF rect=new RectF();
    private final Path litMoon=new Path();
    private int drawnPhase=-1;
    public void moon(int x,int y,MoonMark mark){
        if(mark.step!=drawnPhase){
            drawnPhase=mark.step;
            litMoon.rewind();
            float[] p=mark.lit;
            litMoon.moveTo(p[0],p[1]);
            for(int i=2;i<p.length;i+=2)litMoon.lineTo(p[i],p[i+1]);
            litMoon.close();
        }
        c.save();c.translate(x,y);
        paint.setColor(fade(MoonMark.RIM,screen.clockAlpha));c.drawCircle(0,0,13.5f,paint);
        paint.setColor(fade(MoonMark.SHADE,screen.clockAlpha));c.drawCircle(0,0,12.3f,paint);
        paint.setColor(fade(MoonMark.LIGHT,screen.clockAlpha));c.drawPath(litMoon,paint);
        c.restore();
    }
    Bitmap scene;
    final Bitmap[] tiles=new Bitmap[3];
    Canvas c;
    float ratio,dx,dy;
    final Nav nav;
    final Shelf shelf;
    final Screen screen;
    final LakeSurface lake;
    private boolean oldTheme;
    final android.util.LruCache<String,Drawable> icons;
    CanvasPanel(Context context,Nav navigation,Shelf pins,android.util.LruCache<String,Drawable> cache){
        super(context);
        nav=navigation;shelf=pins;icons=cache;screen=new Screen(this,shelf,nav);
        lake=new LakeSurface(this);
        setFocusable(true);setFocusableInTouchMode(true);
    }
    abstract void pressed();
    abstract void editBar();
    // A calendar check happens on opening, never per frame. Keep an expanded strip
    // stable so a midnight change cannot move another action under the OK key.
    final void revealBar(){
        if(nav.reveal(nav.inBar()?nav.strip:ToolbarActivity.load(getContext(),true)))editBar();
        invalidate();
    }
    abstract void painted();
    // No View, Activity or Context held by the cache. Bitmaps are shared read-only
    // across the temporary window and the regular screen, on the UI thread.
    private static java.lang.ref.SoftReference<Bitmap[]> parked;
    private static boolean parkedOld;
    final void parkImages(){
        lake.release();
        if(scene==null)return;
        parkedOld=oldTheme;
        parked=new java.lang.ref.SoftReference<Bitmap[]>(new Bitmap[]{scene,tiles[0],tiles[1],tiles[2]});
        scene=null;Arrays.fill(tiles,null);
    }
    final void loadImages(){lake.prepare();decodeArt();}
    private void decodeArt(){
        if(scene!=null)return;
        oldTheme=!screen.options.lake();
        Bitmap[] previous=parked==null||parkedOld!=oldTheme?null:parked.get();
        if(previous!=null){
            scene=previous[0];System.arraycopy(previous,1,tiles,0,3);
            return;
        }
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inScaled=false;
        try {
            options.inPreferredConfig=Bitmap.Config.RGB_565;
            scene=BitmapFactory.decodeResource(getResources(),oldTheme?R.drawable.landscape:R.drawable.santan,options);
            options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            int[] icons={R.drawable.app0,R.drawable.app1,R.drawable.app2};
            // Keep native PNG files in the APK, decoding only what the cards need.
            for(int i=0;i<icons.length;i++){
                options.inJustDecodeBounds=true;
                options.inSampleSize=1;
                BitmapFactory.decodeResource(getResources(),icons[i],options);
                int edge=Math.max(options.outWidth,options.outHeight);
                while(edge/options.inSampleSize>256)options.inSampleSize*=2;
                options.inJustDecodeBounds=false;
                tiles[i]=BitmapFactory.decodeResource(getResources(),icons[i],options);
            }
            parkedOld=oldTheme;
            parked=new java.lang.ref.SoftReference<Bitmap[]>(new Bitmap[]{scene,tiles[0],tiles[1],tiles[2]});
        }catch(OutOfMemoryError ignored){}
    }
    final void background(){scene=null;decodeArt();}
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(lake!=null)lake.visibility();
    }
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);if(lake!=null)lake.visibility();
    }
    @Override protected void onDetachedFromWindow(){lake.release();super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas canvas){
        c=canvas;c.drawColor(Screen.INK);c.save();
        ratio=Math.min(getWidth()/1280f,getHeight()/720f);
        dx=(getWidth()-1280*ratio)/2;dy=(getHeight()-720*ratio)/2;
        c.translate(dx,dy);c.scale(ratio,ratio);
        paint.setColor(Screen.WHITE);
        if(scene!=null&&!lake.hasStill()){
            rect.set(0,0,1280,720);c.drawBitmap(scene,null,rect,paint);
        }
        lake.paint(c);
        screen.draw();c.restore();c=null;
        painted();
    }
    private int fade(int col,int a){return a>=255?col:(col&0xffffff)|(((col>>>24)*a/255)<<24);}
    private int inkAlpha(){return screen.drawingClock?screen.clockAlpha:screen.alpha;}
    public void strokeBox(int x,int y,int w,int h,int r,int col,int stroke){
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);
        box(x,y,w,h,r,col);paint.setStyle(Paint.Style.FILL);
    }
    public void box(int x,int y,int w,int h,int r,int color){
        paint.setColor(fade(color,inkAlpha()));rect.set(x,y,x+w,y+h);c.drawRoundRect(rect,r,r,paint);
    }
    public void line(int x,int y,int x2,int y2,int thickness,int col){
        paint.setStrokeWidth(thickness);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(fade(col,inkAlpha()));
        c.drawLine(x,y,x2,y2,paint);
    }
    private void font(int z,boolean heavy){paint.setTextSize(z);paint.setFakeBoldText(heavy);}
    public float width(String s,int z,boolean bold){font(z,bold);return paint.measureText(s);}
    public void text(String s,int x,int y,int z,int color,boolean bold){
        int alpha=inkAlpha();
        font(z,bold);paint.setColor(fade(color,alpha));c.drawText(s,x,y,paint);
    }
    public void icon(String pkg,int x,int y,int side){
        int index=Shelf.featured(pkg);
        if(index>=0 && tiles[index]!=null&&icons.get(pkg)==null){
            paint.setColor(fade(Screen.WHITE,screen.alpha));rect.set(x,y,x+side,y+side);c.drawBitmap(tiles[index],null,rect,paint);return;
        }
        Drawable src=icons.get(pkg);
        if(src!=null){
            int w=Math.max(1,src.getIntrinsicWidth()),h=Math.max(1,src.getIntrinsicHeight());
            int a=w*side/Math.max(w,h),b=h*side/Math.max(w,h);
            int l=x+(side-a)/2,t=y+(side-b)/2;src.setBounds(l,t,l+a,t+b);
            if(screen.alpha!=255)src.setAlpha(screen.alpha);src.draw(c);if(screen.alpha!=255)src.setAlpha(255);
        }else{
            box(x,y,side,side,side/5,0xff397796);
            String label=shelf.label(pkg);
            screen.center(label.length()==0?"?":label.substring(0,label.offsetByCodePoints(0,1)),x+side/2,y+side*2/3,side/2,Screen.WHITE,true);
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getAction()!=MotionEvent.ACTION_UP||ratio<=0)return true;
        if(lake.touch())return true;
        float x=(e.getX()-dx)/ratio,y=(e.getY()-dy)/ratio;
        int i=-1;
        switch(nav.page){
            case Nav.HOME:case Nav.EDIT:{
                boolean ed=nav.page==Nav.EDIT;
                int n=ed?6:nav.favorites;
                for(int j=0;j<n;j++){
                    int left=ed?106+j*182:screen.startX(n)+j*screen.step(n);
                    int top=ed?230:screen.cardTop()-5;
                    if(x>=left&&x<left+(ed?158:screen.span(n))&&y>=top&&y<top+(ed?190:screen.cardH()+5))i=j;
                }
                if(!ed&&y>=595&&y<=674&&x>=72&&x<1208){
                    if(!nav.inBar()){revealBar();return true;}
                    int column=nav.strip.hit(x);
                    if(column>=0)i=n+column;
                }else if(!ed&&nav.inBar()&&y>674&&x>440&&x<840){editBar();return true;}
                break;
            }
            case Nav.ALL:case Nav.PICK:
                if(x>88&&x<1192&&y>=190&&y<604)i=nav.start()+(int)((y-190)/69);
                break;
            case Nav.BRIDGE:if(x>88&&x<1192&&y>=232&&y<616)i=(int)((y-232)/64);break;
            case Nav.PREFS:if(x>88&&x<1192&&y>=246&&y<616)i=(int)((y-246)/74);break;
            case Nav.SETTINGS:if(x>763&&x<1232&&y>=116&&y<561)i=(int)((y-116)/89);break;
            case Nav.DISPLAY:
                if(x>763&&x<1232&&y>=109&&y<578){
                    i=screen.firstRow()+(int)((y-109)/67);
                    if(screen.choices.dirty()&&i!=nav.pos)return true;
                }
                break;
            case Nav.GALLERY:lake.guide();return true;
            case Nav.EXIT:case Nav.CONFIRM:if(y>=469&&y<546&&x>=330&&x<950)i=(x<640)?0:1;break;
        }
        if(i>=0&&i<nav.count()){nav.pos=i;pressed();}
        return true;
    }
}
