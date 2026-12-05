package com.martinmimigames.tinymusicplayer;

import android.annotation.TargetApi;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.Process;

import java.io.IOException;

/**
 * service for playing music
 */
public class Service extends android.app.Service {

  final HWListener hwListener;
  final Notifications notifications;
  /**
   * audio playing logic class
   */
  private AudioPlayer audioPlayer;

  public Service() {
    hwListener = new HWListener(this);
    notifications = new Notifications(this);
  }

  /**
   * unused
   */
  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  /**
   * setup
   */
  @Override
  public void onCreate() {
    hwListener.create();
    notifications.create();
    /* 通知动作由广播回传，登记当前实例供接收 */
    Controls.attach(this);

    super.onCreate();
  }

  /**
   * startup logic
   */
  @Override
  public void onStart(final Intent intent, final int startId) {
    /* 服务被系统重启时没有 intent，直接忽略 */
    if (intent == null) return;

    /* 外部打开或分享进来的文件 */
    if (intent.getAction() != null) {
      switch (intent.getAction()) {
        case Intent.ACTION_VIEW -> setAudio(intent.getData());
        case Intent.ACTION_SEND -> setAudio(intent.getParcelableExtra(Intent.EXTRA_STREAM));
      }
      return;
    }

    /* 通知栏与媒体键发来的控制指令 */
    handleControl(intent.getByteExtra(Launcher.TYPE, Launcher.NULL));
  }

  /**
   * 执行一条控制指令；没有在播放时忽略除关闭以外的指令
   *
   * @param type 指令类型，取值见 {@link Launcher}
   */
  void handleControl(byte type) {
    /* 关闭不依赖播放器，播放失败后也要能退出 */
    if (type == Launcher.KILL) {
      shutdown();
      return;
    }
    if (audioPlayer == null) return;

    var isPlaying = audioPlayer.isPlaying();
    var isLooping = audioPlayer.isLooping();
    switch (type) {
      case Launcher.PLAY_PAUSE -> setState(!isPlaying, isLooping);
      case Launcher.PLAY -> setState(true, isLooping);
      case Launcher.PAUSE -> setState(false, isLooping);
      case Launcher.LOOP -> {
        /* 先记下新状态，换音频或重开应用时沿用 */
        PlaybackSettings.setLooping(this, !isLooping);
        setState(isPlaying, !isLooping);
      }
    }
  }

  void setAudio(final Uri audioLocation) {
    try {
      /* 循环设置跨音频保留，打开新音频时沿用上次的选择 */
      var looping = PlaybackSettings.isLooping(this);

      /* get audio playback logic and start async */
      audioPlayer = new AudioPlayer(this, audioLocation, looping);
      audioPlayer.start();

      /* 通知与媒体卡片共用同一个文件名 */
      var title = notifications.getTitle(audioLocation);
      hwListener.setMetadata(title);

      /* create notification for playback control */
      notifications.getNotification(title, looping);

      /* start service as foreground */
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ECLAIR)
        startForeground(Notifications.NOTIFICATION_ID, notifications.notification);

    } catch (IllegalArgumentException e) {
      Exceptions.throwError(this, Exceptions.IllegalArgument);
    } catch (SecurityException e) {
      Exceptions.throwError(this, Exceptions.Security);
    } catch (IllegalStateException e) {
      Exceptions.throwError(this, Exceptions.IllegalState);
    } catch (IOException e) {
      Exceptions.throwError(this, Exceptions.IO);
    }
  }

  /**
   * Switch to player component state
   */
  void setState(boolean playing, boolean looping) {
    audioPlayer.setState(playing, looping);
    hwListener.setState(playing, looping);
    notifications.setState(playing, looping);
  }

  /**
   * 播放自然结束后的状态切换：保留服务与通知，只把控制条切回暂停
   */
  void onPlaybackCompleted() {
    var looping = audioPlayer.isLooping();
    hwListener.setState(false, looping);
    notifications.setState(false, looping);
  }

  /**
   * 结束播放、撤下前台状态与通知并终止进程
   */
  private void shutdown() {
    /* release the player while the process is still alive */
    if (audioPlayer != null) audioPlayer.interrupt();

    /* leaving the foreground state lets the system drop the process
       instead of keeping it pinned for the playback service */
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ECLAIR)
      stopForeground(true);
    notifications.destroy();

    stopSelf();

    /* stopSelf alone leaves an empty cached process behind */
    Process.killProcess(Process.myPid());
  }

  /**
   * forward to startup logic for newer androids
   */
  @TargetApi(Build.VERSION_CODES.ECLAIR)
  @Override
  public int onStartCommand(final Intent intent, final int flags, final int startId) {
    onStart(intent, startId);
    return START_STICKY;
  }

  /**
   * service killing logic
   */
  @Override
  public void onDestroy() {
    notifications.destroy();
    hwListener.destroy();
    Controls.detach(this);
    /* 播放器可能尚未创建 */
    if (audioPlayer != null && !audioPlayer.isInterrupted()) audioPlayer.interrupt();

    super.onDestroy();
  }
}
