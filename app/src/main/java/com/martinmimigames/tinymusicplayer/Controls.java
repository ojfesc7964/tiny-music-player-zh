package com.martinmimigames.tinymusicplayer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 通知动作的接收方：把指令转交给正在运行的播放服务
 */
public class Controls extends BroadcastReceiver {

  /**
   * 当前运行中的服务实例，创建时登记、销毁时清除
   */
  private static Service service;

  static void attach(Service instance) {
    service = instance;
  }

  static void detach(Service instance) {
    if (service == instance) service = null;
  }

  @Override
  public void onReceive(Context context, Intent intent) {
    /* 服务未运行时通知也不会存在，直接忽略 */
    var target = service;
    if (target == null) return;
    target.handleControl(intent.getByteExtra(Launcher.TYPE, Launcher.NULL));
  }
}
