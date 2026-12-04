package com.martinmimigames.tinymusicplayer;

import android.content.Context;

import mg.utils.notify.ToastHelper;

final class Exceptions {
  /* 错误原因对应的字符串资源 id，由调用方按需传给 throwError */
  static final int IllegalArgument = R.string.error_requires_cookies;
  static final int IllegalState = R.string.error_unusable_player_state;
  static final int IO = R.string.error_read;
  static final int Security = R.string.error_protected;

  /**
   * 按设备当前语言解析文案并弹出长 Toast 上报错误
   *
   * @param context 用于获取字符串资源与显示 Toast
   * @param msgRes  错误文案的字符串资源 id
   */
  static void throwError(Context context, int msgRes) {
    ToastHelper.showLong(context, context.getString(msgRes));
  }
}
