# 迷你音乐播放器

![图标](docs/images/icon.png)

轻量、简洁、兼容性强的通知栏音频播放器，支持 Android 1.0 及以上系统。

通过「打开方式」或「分享」把音频/视频文件交给本应用即可播放，也可以启动应用后自行选择文件。

## 功能

- 通知栏控制：播放/暂停、循环、关闭三个按键；通知只显示文件名标题，标题下方直接是按键，没有状态正文
- 循环按钮随状态切换图标：未循环是双箭头，循环中箭头中间多一个「1」，与播放/暂停按钮一样点一下就变
- 循环开关会被记住：换音频、关闭后重新打开都沿用上次的选择
- 通知常驻：播放期间无法划掉，只能通过「关闭」按钮移除，避免音乐在播放却失去控制入口
- 关闭即彻底退出：点「关闭」（或按媒体停止键）会释放播放器、撤下通知并终止进程，后台不残留任何进程
- 支持设备本身可解码的全部音视频格式
- 安装包约 36 kB（v1.3 发布包）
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
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | 声明媒体播放类型的前台服务，Android 14 起必需 |
| `POST_NOTIFICATIONS` | 显示播放控制通知；Android 13 起未授权会跳转系统设置页 |
| `READ_EXTERNAL_STORAGE` | 仅在 Android 12L 及以下用于读取音频文件 |

## 构建

需要 openjdk-17、Android SDK Platform 36、Build-Tools 35.0.0，以及项目根目录下的 `keystore.properties`（`app/build.gradle` 在配置阶段就会读取它，调试构建同样需要）。

```sh
# 获取 mg.utils 子模块
git submodule update --init

# 构建调试包
./gradlew assembleDebug
```

也可以使用仓库内的 Dockerfile（`docker build . --output .`）或 GitHub Actions 的 `build` 工作流构建。

## 发布

发布由 `.github/workflows/release.yml` 完成，只能手动触发：Actions → `release` → Run workflow。

输入项：

| 输入 | 说明 |
| --- | --- |
| `tag` | 版本标签，必须是 `v1.3` / `v1.3.1` 这类点分数字 |
| `build_type` | `release` 用发布密钥签名，`debug` 用临时调试密钥，仅用于测试 |
| `draft` | 是否先发草稿，默认 `true` |
| `prerelease` | 是否标记为预发布 |
| `overwrite` | 同名 release 已存在时是否删除重建，默认 `false` |

首次使用前需要在仓库 Secrets 中配置发布密钥（Settings → Secrets and variables → Actions）：

| Secret | 内容 |
| --- | --- |
| `KEYSTORE_BASE64` | 密钥库文件经 `base64 -w0` 编码后的单行文本 |
| `KEYSTORE_PASSWORD` | 密钥库密码 |
| `KEY_ALIAS` | 密钥别名 |
| `KEY_PASSWORD` | 密钥密码 |

工作流会依次校验 tag、写入 `keystore.properties`、执行 `assembleRelease`、用 `apksigner verify` 校验签名，然后上传 `tiny-music-player-<tag>-release.apk` 与 `.sha256` 并创建 GitHub Release。缺少任一 Secret 会在构建前直接报出具体名称。

注意：`AndroidManifest.xml` 里的 `versionCode` 与 `versionName` 不会自动改写，发版前需手动递增；`KEY_ALIAS` 存为 Secret 后日志中所有同名文本会被替换成 `***`，属正常现象。

## 版本

- v1.3
  - 新增循环播放，可在通知栏内切换
  - 循环开关跨音频保留，换音频或重开应用后沿用上次的选择
  - 通知栏去掉播放状态正文，标题下方直接是三个按键
  - 循环按键按状态切换图标与无障碍描述，与播放/暂停按键的写法一致
  - 通知栏控制改为常驻，关闭时彻底结束进程并清除通知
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
