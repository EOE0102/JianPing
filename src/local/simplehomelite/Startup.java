package local.simplehomelite;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** System boot only. A power button wake or an app update is not a boot. */
public final class Startup extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        if(intent!=null&&Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())){
            BridgeService.afterBoot(c);
        }
    }
}
