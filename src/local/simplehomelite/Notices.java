package local.simplehomelite;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStreamReader;

/** Contains only bundled text. Works with network disabled. */
public final class Notices extends Activity {
    private ScrollView list;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        list=new ScrollView(this);list.setBackgroundColor(Screen.INK);
        TextView text=new TextView(this);
        int pad=getResources().getDisplayMetrics().widthPixels/16;
        text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,Math.max(16,pad*.29f));
        text.setTextColor(Screen.WHITE);text.setPadding(pad,pad/2,pad,pad);
        StringBuilder out=new StringBuilder("隐私与许可    ·    上下翻页，返回退出\n\n");
        for(String file:new String[]{"NOTICE.txt","LICENSE.txt","places.txt","Conscrypt-NOTICES.txt"}){
            try(BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open(file),"UTF-8"))){
                String s;while((s=r.readLine())!=null)out.append(s).append('\n');
                out.append("\n\n");
            }catch(java.io.IOException ex){out.append("文件读取失败  ").append(file);}
        }
        text.setText(out.toString());list.addView(text);setContentView(list);
    }
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_DPAD_DOWN||key==KeyEvent.KEYCODE_DPAD_UP){
            list.smoothScrollBy(0,(key==KeyEvent.KEYCODE_DPAD_DOWN?1:-1)*list.getHeight()/2);
            return true;
        }
        return super.onKeyDown(key,e);
    }
}
