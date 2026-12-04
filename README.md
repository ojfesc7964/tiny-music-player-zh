# 迷你音乐播放器

![图标](docs/images/icon.png)

轻量、简洁、兼容性强的通知栏音频播放器，支持 Android 1.0 及以上系统。

通过「打开方式」或「分享」把音频/视频文件交给本应用即可播放，也可以启动应用后自行选择文件。

## 功能

- 通知栏控制：播放、暂停、循环、关闭
- 支持设备本身可解码的全部音视频格式
- 体积小于 20 kB
- 免费、无广告、无统计、无隐藏选项
- 界面文案走字符串资源，随系统语言切换中英文
- 兼容 Android 1.0 起的系统，实测覆盖 Android 2.3 及以上

## 语言

文案集中存放在字符串资源中，默认英文，简体中文见 `values-zh`：

- `app/src/main/res/values/strings.xml`：英文（默认）
- `app/src/main/res/values-zh/strings.xml`：简体中文

新增语言只需增加对应的 `values-xx/strings.xml`，无需改动代码。

## 权限

| 权限 | 用途 |
| --- | --- |
| `FOREGROUND_SERVICE` | 切到其他应用后继续播放 |
| `POST_NOTIFICATIONS` | 显示播放控制通知；Android 13 起未授权会跳转系统设置页 |
| `READ_EXTERNAL_STORAGE` | 在旧版本系统上读取音频文件，新版本不需要 |

## 构建

需要 openjdk-17、Android SDK，以及项目根目录下的 `keystore.properties`。

```sh
# 获取 mg.utils 子模块
git submodule update --init

# 构建调试包
./gradlew assembleDebug
```

也可以使用仓库内的 Dockerfile（`docker build . --output .`）或 GitHub Actions 构建。

## 版本

- v1.3
  - 新增循环播放，可在通知栏内切换
  - 通知分类描述更清晰
  - 新增简体中文界面
- v1.2
  - 修复旧版本系统无权限读取音频的问题
  - 修复播放失败时通知不消失
  - 错误提示显示时间延长
  - 修复打开文件的结果判断
  - 通知外观与系统更贴合
  - 缩减安装包体积
- v1.1
  - 修复重复弹出文件选择器
  - 更换图标
  - 缩减安装包体积
- v1.0
  - 首次发布

## 许可

本项目以 GPL 授权发布，使用或分发前请阅读 [LICENSE.md](LICENSE.md)。
