package local.simplehomelite;
import java.util.ArrayList;
import java.util.List;
final class Shelf {
    static final String[] KEYS={"com.newtv.cboxtv","com.xiaodianshi.tv.yst","org.xbmc.kodi"};
    static final String[] LABELS={"央视频","云视听","Kodi"};
    final List<String> pins=new ArrayList<String>();
    final List<String> keys=new ArrayList<String>(),labels=new ArrayList<String>();
    static int featured(String pkg){for(int i=0;i<3;i++)if(KEYS[i].equals(pkg))return i;return -1;}
    void restore(String saved){
        pins.clear();
        if(saved==null){for(String pkg:KEYS)pins.add(pkg);return;}
        for(String p:saved.split(","))if(!p.isEmpty()&&!pins.contains(p)&&pins.size()<6)pins.add(p);
    }
    String serialize(){
        StringBuilder b=new StringBuilder();
        for(String p:pins){if(b.length()>0)b.append(',');b.append(p);}
        return b.toString();
    }
    // Selecting an existing shortcut swaps positions. Unpinning never uninstalls.
    void set(int place,String pkg) {
        if(place<0||place>=6)return;
        if(pkg==null){if(place<pins.size())pins.remove(place);return;}
        int old=pins.indexOf(pkg);
        if(place>=pins.size()){
            if(old>=0)pins.remove(old);
            pins.add(pkg);
        }else{
            if(old>=0)pins.set(old,pins.get(place));
            pins.set(place,pkg);
        }
    }
    String label(String p) {
        int f=featured(p);if(f>=0)return LABELS[f];
        int index=keys.indexOf(p);return index<0?p:labels.get(index);
    }
}
