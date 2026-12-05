package com.martinmimigames.tinymusicplayer;


import static android.content.Intent.EXTRA_KEY_EVENT;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;

/**
 * Hardware Listener for button controls
 */
public class HWListener extends BroadcastReceiver {

  /**
   * 媒体卡片上「关闭」按钮的动作标识
   */
  private static final String CUSTOM_CLOSE = "com.martinmimigames.tinymusicplayer.CLOSE";
  /**
   * 媒体卡片上「循环」按钮的动作标识
   */
  private static final String CUSTOM_LOOP = "com.martinmimigames.tinymusicplayer.LOOP";

  private Service service;
  private MediaSession mediaSession;
  private ComponentName cn;

  /**
   * Required for older android versions,
   * initialized by the system
   */
  public HWListener() {
    super();
  }

  /**
   * Returns an instance, only useful when SDK_INT >= LOLLIPOP
   *
   * @param service the music service
   */
  public HWListener(Service service) {
    this.service = service;
  }

  /**
   * Initializer, only useful when SDK_INT >= LOLLIPOP
   */
  void create() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      mediaSession = new MediaSession(service, HWListener.class.toString());

      /* 卡片上的按钮直接回调进本进程，不派发 PendingIntent，通知栏不会因此收起 */
      mediaSession.setCallback(new MediaSession.Callback() {
        @Override
        public void onPlay() {
          service.handleControl(Launcher.PLAY);
        }

        @Override
        public void onPause() {
          service.handleControl(Launcher.PAUSE);
        }

        @Override
        public void onStop() {
          service.handleControl(Launcher.KILL);
        }

        @Override
        public void onCustomAction(String action, Bundle extras) {
          switch (action) {
            case CUSTOM_CLOSE -> service.handleControl(Launcher.KILL);
            case CUSTOM_LOOP -> service.handleControl(Launcher.LOOP);
          }
        }
      });

      /* 初始状态：媒体卡片显示标题与三个按钮，循环按钮沿用上次的设置 */
      pushPlaybackState(PlaybackState.STATE_NONE, PlaybackSettings.isLooping(service));

      mediaSession.setActive(true);
    } else {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.FROYO) {
        cn = new ComponentName(service, HWListener.class);
        ((AudioManager) service.getSystemService(Context.AUDIO_SERVICE)).registerMediaButtonEventReceiver(cn);
      }
      service.registerReceiver(this, new IntentFilter(Intent.ACTION_MEDIA_BUTTON));
    }
  }

  /**
   * 构造自定义控制按钮，图标以资源 id 提供，由系统按应用资源加载
   *
   * @param action  动作标识，回调时据此分发
   * @param name    按钮的无障碍描述
   * @param iconRes 按钮图标资源
   * @return 可加入播放状态的自定义动作
   */
  private PlaybackState.CustomAction buildCustomAction(String action, String name, int iconRes) {
    return new PlaybackState.CustomAction.Builder(action, name, iconRes).build();
  }

  /**
   * 按播放与循环状态重建会话状态并推送，媒体卡片上的按钮随之更新
   *
   * @param state   PlaybackState 的播放状态
   * @param looping 是否循环，决定循环按钮的图标与描述
   */
  private void pushPlaybackState(int state, boolean looping) {
    /* 每次重建，避免自定义按钮重复累积而残留旧图标 */
    var builder = new PlaybackState.Builder();
    /* 不声明上一首/下一首，空出的两个槽位留给自定义按钮 */
    builder.setActions(
      PlaybackState.ACTION_PLAY
        | PlaybackState.ACTION_PAUSE
        | PlaybackState.ACTION_PLAY_PAUSE);
    builder.addCustomAction(buildCustomAction(
      CUSTOM_CLOSE, service.getString(R.string.notification_action_close), R.drawable.ic_close));
    builder.addCustomAction(buildCustomAction(
      CUSTOM_LOOP,
      service.getString(looping ? R.string.notification_action_loop_on : R.string.notification_action_loop_off),
      looping ? R.drawable.ic_loop_on : R.drawable.ic_loop));
    builder.setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1);
    mediaSession.setPlaybackState(builder.build());
  }

  /**
   * 把文件名写入媒体会话，系统媒体卡片据此显示标题
   *
   * @param title 正在播放的文件名
   */
  void setMetadata(String title) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      mediaSession.setMetadata(new MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, title)
        .build());
    }
  }

  /**
   * 媒体会话令牌，供通知以 MediaStyle 绑定
   *
   * @return 令牌，android 5 以下返回 null
   */
  MediaSession.Token getToken() {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
      ? mediaSession.getSessionToken()
      : null;
  }

  /**
   * Switch playback state, only useful when SDK_INT >= LOLLIPOP
   */
  void setState(boolean playing, boolean looping) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      pushPlaybackState(
        playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, looping);
    }
  }

  /**
   * Get ready to be destroyed, only useful when SDK_INT >= LOLLIPOP
   */
  void destroy() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      mediaSession.setActive(false);
      mediaSession.release();
    } else {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.FROYO) {
        ((AudioManager) service.getSystemService(Context.AUDIO_SERVICE)).unregisterMediaButtonEventReceiver(cn);
      }
      service.unregisterReceiver(this);
    }
  }

  /**
   * Responds to media keycodes on android versions without media sessions.
   * Does not connect directly to service variable because service may not be initialized.
   */
  @Override
  public void onReceive(Context context, Intent intent) {
    var event = (KeyEvent) intent.getParcelableExtra(EXTRA_KEY_EVENT);
    if (event == null || event.getAction() != KeyEvent.ACTION_DOWN) return;

    byte type;
    switch (event.getKeyCode()) {
      case KeyEvent.KEYCODE_MEDIA_PLAY -> type = Launcher.PLAY;
      case KeyEvent.KEYCODE_MEDIA_PAUSE -> type = Launcher.PAUSE;
      case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> type = Launcher.PLAY_PAUSE;
      case KeyEvent.KEYCODE_MEDIA_STOP -> type = Launcher.KILL;
      default -> {
        return;
      }
    }

    /* 服务已存在时直接处理，避免重复启动服务 */
    if (service != null) {
      service.handleControl(type);
      return;
    }

    var relay = new Intent(context, Service.class);
    relay.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_HISTORY);
    relay.putExtra(Launcher.TYPE, type);
    context.startService(relay);
  }
}
