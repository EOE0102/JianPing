package local.simplehomelite;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.provider.Settings;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Reads advertised public entries. Launches only the specific destination chosen by the user. */
final class Apps {
    private static final String SHARP="com.sharp.launcher3", MY_APPS="com.sharp.myapps";
    // This category is optional on KitKat and does not require Leanback libraries.
    private static final String TV="android.intent.category.LEANBACK_LAUNCHER";
    private static final String[] CATEGORIES={Intent.CATEGORY_LAUNCHER,TV};
    private static final String[] SKIP={"hotel","factory","ipaneltest","test","diagnostic",
        "engineering","engineermode","servicemenu","servicemode","maintenance","calibrat",
        "recovery","firmware","upgrade","updater","otaupdate","setupwizard","provision",
        "lockscreen","btbinder","roottool","kingroot","tvterminal","usbclone","burnin",
        "ctsmenu","ctssetting","debug","adbsettings","factoryreset","masterclear",
        "工厂","老化","测试","酒店","宾馆","维修","维护","工程模式","工程菜单","恢复出厂","系统升级",
        "本地升级","刷机","校准","调试","用户向导","锁屏","cts设置","开发者选项","开发人员选项"};
    private static final int ICON_EDGE=104;

    static final class Item {
        final String pkg,label;
        final ComponentName component;
        private final String category;
        private Item(ActivityInfo a,String name,String cat){
            pkg=a.packageName; label=name; component=new ComponentName(pkg,a.name);
            category=cat;
        }
    }

    private final Context context;
    private final PackageManager pm;
    Apps(Context c){
        context=c.getApplicationContext();
        pm=context.getPackageManager();
    }
    private List<ResolveInfo> query(Intent i,int flags){
        try {
            List<ResolveInfo> rows=pm.queryIntentActivities(i,flags);
            if(rows!=null)return rows;
        }catch(RuntimeException ignored){}
        return Collections.emptyList();
    }
    private boolean allowed(ActivityInfo a){
        return a!=null && a.packageName!=null && a.name!=null && a.enabled && a.exported
            && a.applicationInfo!=null && a.applicationInfo.enabled
            && (a.permission==null || a.permission.length()==0 ||
                pm.checkPermission(a.permission,context.getPackageName())==PackageManager.PERMISSION_GRANTED);
    }
    private boolean filtered(ActivityInfo a,String name,boolean originalHome){
        if(context.getPackageName().equals(a.packageName))return true;
        if(SHARP.equals(a.packageName) && !originalHome)return true;
        String key=(a.packageName+"|"+a.name+"|"+a.targetActivity+"|"+name)
            .toLowerCase(Locale.US).replace(" ","").replace("_","").replace("-","");
        for(String part:SKIP)if(key.contains(part))return true;
        return false;
    }
    private String label(ResolveInfo r) {
        try{
            CharSequence value=r.loadLabel(pm);
            if(value!=null){
                String name=value.toString().replace('\n',' ').replace('\r',' ').trim();
                if(name.length()>0)return name;
            }
        }catch(RuntimeException ignored){}
        return r.activityInfo.packageName;
    }
    // Call on a worker for visible tiles only. Bounds first, no full-size
    // drawable inflation or shared mutable bitmap cache on this low-RAM TV.
    Drawable iconFor(Item item){
        if(item==null)return null;
        try{
            ActivityInfo a=pm.getActivityInfo(item.component,0);
            if(!allowed(a))return null;
            Resources res=pm.getResourcesForApplication(a.applicationInfo);
            Bitmap image=thumbnail(res,a.icon);
            if(image==null && a.applicationInfo.icon!=a.icon)
                image=thumbnail(res,a.applicationInfo.icon);
            if(image==null)return null;
            image.setDensity(context.getResources().getDisplayMetrics().densityDpi);
            return new BitmapDrawable(context.getResources(),image);
        }catch(PackageManager.NameNotFoundException ignored){return null;}
        catch(RuntimeException ignored){return null;}
        catch(OutOfMemoryError ignored){return null;}
    }
    private static Bitmap thumbnail(Resources res,int id){
        if(id==0)return null;
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inScaled=false;
        opts.inJustDecodeBounds=true;
        BitmapFactory.decodeResource(res,id,opts);
        int edge=Math.max(opts.outWidth,opts.outHeight);
        if(opts.outWidth<=0||opts.outHeight<=0||edge>8192)return null;
        opts.inJustDecodeBounds=false;
        opts.inSampleSize=1;
        while(edge/opts.inSampleSize>2*ICON_EDGE)opts.inSampleSize*=2;
        Bitmap src=BitmapFactory.decodeResource(res,id,opts);
        if(src==null)return null;
        int w=src.getWidth(),h=src.getHeight();
        if(Math.max(w,h)<=ICON_EDGE)return src;
        float ratio=(float)ICON_EDGE/Math.max(w,h);
        Bitmap scaled=Bitmap.createScaledBitmap(src,Math.max(1,Math.round(w*ratio)),
                                                Math.max(1,Math.round(h*ratio)),true);
        if(scaled!=src)src.recycle();
        return scaled;
    }
    private static Intent main(String category,String pkg){
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(category);
        if(pkg!=null)i.setPackage(pkg);
        return i;
    }
    Item pinned(String pkg){
        for(String category:CATEGORIES){
            for(ResolveInfo r:query(main(category,pkg),0)){
                ActivityInfo a=r==null?null:r.activityInfo;
                if(!allowed(a)||!pkg.equals(a.packageName))continue;
                String name=label(r);
                if(!filtered(a,name,false))return new Item(a,name,category);
            }
        }
        return null;
    }
    List<Item> list(){
        ArrayList<Item> result=new ArrayList<Item>();
        Set<String> seen=new HashSet<String>();
        for(String category:CATEGORIES){
            for(ResolveInfo r:query(main(category,null),0)){
                try{
                    ActivityInfo a=r==null?null:r.activityInfo;
                    if(!allowed(a)||seen.contains(a.packageName))continue;
                    String name=label(r);
                    if(filtered(a,name,false))continue;
                    result.add(new Item(a,name,category));
                    seen.add(a.packageName);
                }catch(RuntimeException ignored){}
            }
        }
        final Collator order=Collator.getInstance(Locale.CHINA);
        Collections.sort(result,new Comparator<Item>(){
            public int compare(Item x,Item y){
                int diff=order.compare(x.label,y.label);
                return diff!=0?diff:x.pkg.compareTo(y.pkg);
            }
        });
        return result;
    }

    // Resolve again at click time in case the selected app was updated or removed.
    private boolean open(Context host,Intent i,int flags,ComponentName expected,boolean systemOnly){
        if(host==null||(host instanceof Activity&&((Activity)host).isFinishing()))return false;
        for(ResolveInfo r:query(i,flags)){
            try{
                ActivityInfo a=r==null?null:r.activityInfo;
                if(!allowed(a))continue;
                if(i.getPackage()!=null&&!i.getPackage().equals(a.packageName))continue;
                if(systemOnly && (a.applicationInfo.flags &
                    (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0)continue;
                ComponentName target=new ComponentName(a.packageName,a.name);
                if(expected!=null&&!expected.equals(target))continue;
                if(filtered(a,label(r),i.hasCategory(Intent.CATEGORY_HOME)))continue;
                Intent to=new Intent(i).setComponent(target);
                if(!(host instanceof Activity)||Intent.ACTION_MAIN.equals(i.getAction()))to.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                host.startActivity(to);
                return true;
            }catch(RuntimeException ignored){return false;}
        }
        return false;
    }
    boolean launch(Activity host,Item item){
        return item!=null && open(host,main(item.category,item.pkg),0,item.component,false);
    }
    boolean launchPackage(Context host,String pkg){
        if(pkg==null||pkg.trim().length()==0||context.getPackageName().equals(pkg)
                ||SHARP.equals(pkg))return false;
        for(String cat:CATEGORIES)if(open(host,main(cat,pkg),0,null,false))return true;
        return false;
    }
    boolean sharp(Context host){
        return open(host,main(Intent.CATEGORY_HOME,SHARP),PackageManager.MATCH_DEFAULT_ONLY,null,true);
    }
    boolean myApps(Context host){
        return launchPackage(host,MY_APPS);
    }
    boolean settings(Context host){
        return open(host,new Intent(Settings.ACTION_SETTINGS),PackageManager.MATCH_DEFAULT_ONLY,null,true);
    }
    boolean manage(Activity host){
        return open(host,new Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
                    PackageManager.MATCH_DEFAULT_ONLY,null,true) || settings(host);
    }
}
