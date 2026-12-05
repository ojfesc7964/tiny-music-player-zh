package com.martinmimigames.tinymusicplayer;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.OpenableColumns;
import android.widget.RemoteViews;

import java.io.File;

import mg.utils.notify.NotificationHelper;

class Notifications {

  /**
   * notification channel id
   */
  public static final String NOTIFICATION_CHANNEL = "nc";
  /**
   * notification id
   */
  public static final int NOTIFICATION_ID = 1;
  private final Service service;
  /**
   * notification for playback control
   */
  Notification notification;
  Notification.Builder builder;

  /**
   * 建通知时保存的文件名与三个控制意图，状态变化时据此重建
   */
  private String title;
  private PendingIntent playPauseIntent;
  private PendingIntent killIntent;
  private PendingIntent loopIntent;
  /**
   * 当前播放与循环状态，决定播放按钮的图标、文字与状态文案
   */
  private boolean playing = true;
  private boolean looping = false;

  public Notifications(Service service) {
    this.service = service;
  }

  public void create() {
    if (Build.VERSION.SDK_INT >= 26) {
      /* 渠道名称与描述取自字符串资源，随系统语言显示 */
      var name = service.getString(R.string.notification_channel_name);
      var description = service.getString(R.string.notification_channel_description);
      var importance = NotificationManager.IMPORTANCE_LOW;
      var notificationChannel = NotificationHelper.setupNotificationChannel(service, NOTIFICATION_CHANNEL, name, description, importance);
      notificationChannel.setSound(null, null);
      notificationChannel.setVibrationPattern(null);
    }
  }

  /**
   * setup notification properties
   *
   * @param title           title of notification (title of file)
   * @param playPauseIntent pending intent for pause/play audio
   * @param killIntent      pending intent for closing the service
   * @param loopIntent      pending intent for toggling loop mode
   */
  void setupNotificationBuilder(String title, PendingIntent playPauseIntent, PendingIntent killIntent, PendingIntent loopIntent) {
    if (Build.VERSION.SDK_INT < 11) return;

    /* 每次都新建 builder，播放与暂停按钮才能随状态替换图标与文字 */
    if (Build.VERSION.SDK_INT >= 26) {
      builder = new Notification.Builder(service, NOTIFICATION_CHANNEL);
    } else {
      builder = new Notification.Builder(service);
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
      builder.setCategory(Notification.CATEGORY_SERVICE);
      /* 绑定会话后系统把它渲染成媒体卡片，按钮走会话回调 */
      var token = service.hwListener.getToken();
      if (token != null) {
        builder.setStyle(new Notification.MediaStyle().setMediaSession(token));
      }
    }

    builder.setSmallIcon(R.drawable.ic_notif);
    builder.setContentTitle(title);
    builder.setSound(null);
    builder.setVibrate(null);
    /* ongoing marks it no-clear, so a swipe cannot hide the playback
       control and closing is the only way to remove it */
    builder.setOngoing(true);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      /* 正文只显示当前状态，切换交给下面的按钮 */
      builder.setContentText(stateText());
      /* 播放与暂停各是一个独立按钮，点通知正文不再切换状态 */
      builder.addAction(
        playing ? R.drawable.ic_pause : R.drawable.ic_play,
        service.getString(playing ? R.string.notification_action_pause : R.string.notification_action_play),
        playPauseIntent);
      builder.addAction(R.drawable.ic_loop, service.getString(R.string.notification_action_loop), loopIntent);
      builder.addAction(R.drawable.ic_close, service.getString(R.string.notification_action_close), killIntent);
    } else {
      builder.setContentText(service.getString(R.string.notification_tap_to_close));
      builder.setContentIntent(killIntent);
    }
  }

  /**
   * 按当前状态生成通知正文
   *
   * @return 播放或暂停的提示文案，循环时追加后缀
   */
  private String stateText() {
    if (playing)
      return service.getString(looping ? R.string.notification_state_playing_looping : R.string.notification_state_playing);
    return service.getString(looping ? R.string.notification_state_paused_looping : R.string.notification_state_paused);
  }

  /**
   * Switch playback state
   */
  void setState(boolean playing, boolean looping) {
    this.playing = playing;
    this.looping = looping;

    /* 通知还没建好时只记状态，建通知时会按最新状态生成 */
    if (title == null) return;

    // no notification controls < Jelly bean
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      /* 重建通知以替换播放/暂停按钮 */
      setupNotificationBuilder(title, playPauseIntent, killIntent, loopIntent);
      buildNotification();
      update();
    }
  }

  /**
   * Generate pending intents for service control
   *
   * @param id     the id for the intent
   * @param action the control action
   * @return the pending intent generated
   */
  PendingIntent genIntent(int id, byte action) {
    /* flags for control logics on notification */
    var pendingIntentFlag = PendingIntent.FLAG_IMMUTABLE;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CUPCAKE)
      pendingIntentFlag |= PendingIntent.FLAG_UPDATE_CURRENT;

    /* 广播而非服务启动：点击动作不会把应用重新拉到前台 */
    return PendingIntent.getBroadcast(
      service, id,
      new Intent(service, Controls.class).putExtra(Launcher.TYPE, action),
      pendingIntentFlag);
  }

  /**
   * generate new notification
   */
  void genNotification() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
      buildNotification();
    } else {
      notification = new Notification();
    }
  }

  /**
   * build notification from notification builder
   */
  void buildNotification() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
      notification = builder.build();
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
      notification = builder.getNotification();
    }
  }

  /**
   * setup notification properties
   *
   * @param title      title of notification (title of file)
   * @param killIntent pending intent for closing the service
   */
  void setupNotification(String title, PendingIntent killIntent) {
    if (Build.VERSION.SDK_INT < 11) {
      notification.contentView = new RemoteViews("com.martinmimigames.tinymusicplayer", R.layout.notif);
      notification.icon = R.drawable.ic_notif; // icon display
      notification.audioStreamType = AudioManager.STREAM_MUSIC;
      notification.sound = null;
      notification.contentIntent = killIntent;
      notification.contentView.setTextViewText(R.id.notif_title, title);
      notification.vibrate = null;
      /* the builder path is unavailable here, so the same no-clear
         behaviour is set through the legacy flags */
      notification.flags |= Notification.FLAG_ONGOING_EVENT | Notification.FLAG_NO_CLEAR;
    }
  }

  /**
   * 解析音频的可显示文件名，内容 URI 没有文件路径时向提供方查询
   *
   * @param uri 音频的位置
   * @return 可显示的文件名，解析失败时退回最后一段路径
   */
  String getTitle(final Uri uri) {
    /* content uris opened from other apps expose no readable path, so the
       provider's display name is asked first */
    var title = (String) null;
    try (var cursor = service.getContentResolver()
      .query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
      if (cursor != null && cursor.moveToFirst()) {
        var index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
        if (index >= 0) title = cursor.getString(index);
      }
    } catch (RuntimeException ignored) {
      /* a refusing provider must not stop the playback notification */
    }
    if (title != null && !title.isEmpty()) return title;

    /* plain file uris still carry a readable path */
    var path = uri.getPath();
    if (path == null) return uri.toString();
    var name = new File(path).getName();
    return name.isEmpty() ? uri.toString() : name;
  }

  /**
   * create and start playback control notification
   *
   * @param title 已解析好的文件名，与媒体卡片标题保持一致
   */
  void getNotification(final String title) {
    /* 记住参数，之后状态变化时重建通知要用 */
    this.title = title;
    this.playing = true;

    /* calls for control logic by starting activity with flags */
    killIntent = genIntent(1, Launcher.KILL);
    playPauseIntent = genIntent(2, Launcher.PLAY_PAUSE);
    loopIntent = genIntent(3, Launcher.LOOP);

    setupNotificationBuilder(title, playPauseIntent, killIntent, loopIntent);
    genNotification();
    setupNotification(title, killIntent);

    update();
  }

  /**
   * update notification content and place on stack
   */
  private void update() {
    NotificationHelper.send(service, NOTIFICATION_ID, notification);
  }

  void destroy() {
    /* remove notification from stack */
    NotificationHelper.unsend(service, NOTIFICATION_ID);
  }
}
