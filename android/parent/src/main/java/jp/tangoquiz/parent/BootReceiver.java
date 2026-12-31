package jp.tangoquiz.parent;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 再起動・アプリ更新・時刻変更のあとに、通知の予約をかけ直す */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { Scheduler.schedule(c); }
}
