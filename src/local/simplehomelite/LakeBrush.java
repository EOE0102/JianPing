package local.simplehomelite;

import android.graphics.*;

/** Android implementation of the small shared drawing API. */
final class LakeBrush implements Lake.BoatInk {
    private static volatile Bitmap dayBoat,nightBoat;
    // Only the worker decodes these small nodpi sprites. Never load art from onDraw.
    static void prepareBoat(android.content.Context app,boolean night){
        if((night?nightBoat:dayBoat)!=null)return;
        try{
            Bitmap sprite=BitmapFactory.decodeResource(app.getResources(),
                    night?R.drawable.dragon_night:R.drawable.dragon_day);
            if(night)nightBoat=sprite;else dayBoat=sprite;
        }catch(OutOfMemoryError ignored){}
    }
    public void dragon(float x,float water,boolean night){
        Bitmap b=night?nightBoat:dayBoat;
        if(b!=null){
            rect.set(x,water-118,x+320,water+4);
            paint.setAlpha(255);c.drawBitmap(b,null,rect,paint);
        }
    }
    Canvas c;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
    private final Path path=new Path();
    private final RectF rect=new RectF();
    private final Shader head=new LinearGradient(0,0,0,281,0x9e001935,0x00001935,Shader.TileMode.CLAMP);
    private final Shader face=new RadialGradient(180,153,290,0x60001a34,0x00001a34,Shader.TileMode.CLAMP);
    private final Shader foot=new LinearGradient(0,488,0,720,0x00041931,0x66041931,Shader.TileMode.CLAMP);
    LakeBrush(){paint.setStrokeCap(Paint.Cap.ROUND);}
    void shade(int clock,int cards){
        if(clock>0){
            paint.setAlpha(clock);paint.setShader(head);c.drawRect(0,0,1280,281,paint);
            paint.setShader(face);c.drawRect(0,0,471,444,paint);
        }
        if(cards>0){paint.setAlpha(cards);paint.setShader(foot);c.drawRect(0,488,1280,720,paint);}
        paint.setShader(null);paint.setAlpha(255);
    }
    void blit(Bitmap b,int a){
        rect.set(0,0,1280,720);
        paint.setAlpha(a);c.drawBitmap(b,null,rect,paint);
    }
    public void fade(float from,float to,int top,int bottom){
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(0,from,0,to,top,bottom,Shader.TileMode.CLAMP));
        c.drawRect(0,from,1280,to,paint);paint.setShader(null);
    }
    public void glow(float x,float y,float r,int color){
        paint.setAlpha(255);
        paint.setShader(new RadialGradient(x,y,r,color,color&0xffffff,Shader.TileMode.CLAMP));
        c.drawRect(x-r,y-r,x+r,y+r,paint);paint.setShader(null);
    }
    public void oval(float x,float y,float rx,float ry,int col){
        rect.set(x-rx,y-ry,x+rx,y+ry);paint.setColor(col);c.drawOval(rect,paint);
    }
    public void stroke(float x,float y,float u,float v,float w,int col){
        paint.setStrokeWidth(w);paint.setColor(col);c.drawLine(x,y,u,v,paint);
    }
    public void fill(float[] p,int color){
        path.rewind();path.moveTo(p[0],p[1]);
        for(int i=2;i<p.length;i+=2)path.lineTo(p[i],p[i+1]);
        path.close();paint.setColor(color);c.drawPath(path,paint);
    }
}
