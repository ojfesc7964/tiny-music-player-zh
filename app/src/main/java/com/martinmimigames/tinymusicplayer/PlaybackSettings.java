package com.martinmimigames.tinymusicplayer;

import android.content.Context;

/**
 * 跨音频保留的播放偏好，存于应用私有的 SharedPreferences
 */
final class PlaybackSettings {
  /* 偏好文件名与键名，改名会让已保存的状态失效 */
  private static final String FILE = "settings";
  private static final String LOOPING = "looping";

  private PlaybackSettings() {
  }

  /**
   * 读取上次记录的循环开关
   *
   * @param context 任意应用上下文
   * @return 是否循环，从未切换过时为 false
   */
  static boolean isLooping(Context context) {
    return context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(LOOPING, false);
  }

  /**
   * 记录循环开关，下次打开音频时沿用
   *
   * @param context 任意应用上下文
   * @param looping 当前的循环状态
   */
  static void setLooping(Context context, boolean looping) {
    /* 同步写盘：关闭按钮会直接结束进程，异步写盘可能来不及落盘 */
    context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
      .edit().putBoolean(LOOPING, looping).commit();
  }
}
