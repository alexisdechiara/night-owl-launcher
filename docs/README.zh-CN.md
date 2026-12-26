<p align="center"><a href="../README.md">English</a> · <a href="README.fr.md">Français</a> · <a href="README.es.md">Español</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.hi.md">हिन्दी</a> · <a href="README.id.md">Bahasa Indonesia</a> · <a href="README.ru.md">Русский</a> · <b>简体中文</b></p>

<p align="center"><img src="../publication/logo/night-owl-512.png" width="144" alt="Night Owl Launcher 徽标：一只猫头鹰，一只眼睛是播放按钮，另一只闭着"></p>

<h1 align="center">Night Owl Launcher</h1>

<p align="center">为在床上用平板看视频而设计的 Android 主屏幕。</p>

Night Owl Launcher 把平板的主屏幕换成一个专为挑选内容而设计的页面：一张大图、你的流媒体应用，以及各平台的热门内容。到了晚上，它会在你选定的时间停止播放，也可以询问你是否还在看。

它是为运行 LineageOS 22.2（Android 15）的 Pixel C 设计的。这是一个个人项目，与文中提到的平台没有任何关系。

## 功能

**挑选内容**

- 自选大图：一条推荐、上次观看的内容、颜色随时间变化的天空，或一幅动态插画（海边、城市、自然、太空、梦境）。每幅插画都有白天和夜晚两个版本，随你所在城市的日出日落切换。
- 大图有三种样式：融入页面、底部圆角的 Material 样式，或卡片。
- 你的流媒体应用，可铺满屏幕宽度或使用固定大小。只显示已安装的应用。
- 热门栏目：Netflix、Disney+、Prime Video、Crunchyroll、Canal+、HBO Max、TF1+ 和 France TV；安装后还支持 ARTE、M6+、Apple TV、Paramount+、MUBI、Pluto TV、Rakuten TV 和 Plex。
- 你的 Twitch 频道，正在直播的排在前面，并带有图片。只需输入频道名。它们会在 Android 的默认应用（Twitch 或 Xtra）中打开。
- “继续观看”“我的片单”和“为你推荐”。推荐在平板上计算。
- 平台允许时，电影和剧集会直接打开；否则会打开标题搜索，或只打开应用。
- Twitch、YouTube、Kick 和 Jellyfin 有图标，但没有热门栏目。Molotov 和 Free TV 也是如此，但需要你自己添加。
- 任何流媒体应用都可以从主屏幕移除再放回，无需卸载。
- 其他任何应用也可以成为平台。如果目录中没有它，它就只会打开，不提供推荐。
- 网页应用也可以：在浏览器中用“添加到主屏幕”安装网站，它就会带着图标加入你的平台。如果网站支持（PWA），它会像应用一样全屏打开。使用 Firefox 时，你的扩展在其中同样有效，包括 uBlock Origin。
- “服务”标签页会推荐你尚未安装的服务，并在你的应用商店中打开其页面。

**在 Discord 上显示**

- Discord Rich Presence，默认关闭：好友可以看到你正在使用的应用和设备（例如“在平板上通过 Xtra 看 Twitch”）、平板或手机标志，以及你愿意显示的标题、海报和进度。没有海报时，会改用平台徽标。快捷方式显示当前应用或 Discord 的徽标，点按即可打开设置。
- 显示方式可以自定义并预览：标题用平台还是视频、每一行的文字、徽标或海报、标志和时间。
- 开启后也支持在 Firefox 中播放的视频：标签页或网页应用，如果页面标题包含网站名称，也会一并显示。隐私标签页的标题绝不会显示。
- 显示哪些应用由你选择。私密应用、已排除的标题和隐私模式绝不会显示。
- 开启后可查看在线好友：带头像和状态的列表、一位指定好友的快捷方式，以及一个叠放在线好友头像的双倍宽按钮。点按后会打开气泡，显示他们的名称、用户名、状态，如果他们也使用 Night Owl，还会显示正在观看的内容。仅供查看，没有消息或通话。主屏幕可见时，Discord 会显示你在线。Discord 不会把他们的其他活动（游戏、音乐）告诉其他应用。

**整理应用**

- 底部有一条类似 Android 任务栏的栏，放置你固定的应用。
- 包含所有应用的抽屉，可通过拖放来移动、固定或隐藏应用。
- 可为任何应用设置另一个名称和图标，仅在此主屏幕中生效。会推荐在服务网站和图标包中找到的图标，也可以使用平板上的图片。
- 支持为 Nova 或 ADW 制作的图标包，在“自定义”的“应用和栏目”标签页中选择。图标包中没有的应用保留原图标。
- “私密”应用会从抽屉中隐藏。在“自定义”中输入平板密码即可打开。

**床上**

- Android 的夜间模式触手可及，让整个屏幕（包括视频）色调更暖。
- 定时器会在 Android 时钟上选定的时间暂停视频，或在 15 分钟、30 分钟、1 小时、2 小时后暂停。
- “还在看吗？”：到了选定时间，问题会显示在视频上方。一分钟内没有回答，视频就会暂停，屏幕熄灭。此选项默认关闭。
- 从主屏幕轻点即可打开的时钟，也可用作屏保。夜间会变得很暗。
- 放松模式提供八种环境音（雨声、海浪、风声、篝火、棕噪音、粉红噪音、白噪音、风扇）、自动停止，以及可去除所选频率的滤波器，适合耳鸣者。它不是治疗手段。声音在平板上生成，无需音频文件或网络。
- Crunchyroll 和 Prime Video 不提供剧集名称：在你允许后，主屏幕会从它们的播放器中读取。
- Netflix 不会说明正在播放哪部剧。在同样的权限下，主屏幕会从详情页或播放按钮读取名称，之后通过图片识别该剧。没有权限时，你可以手动输入一次名称。
- 右上角的眼睛可打开观看记录设置（测试版）。记录标题时它是彩色的；隐私模式下它带有斜线：此时记录会隐藏，也不会记录任何内容。
- 同一面板会显示历史记录：你看到哪里，以及可以更正的名称、图片和集数。标题再次出现时会记住你的更正。

**自定义**

- 八种语言：英语、法语、西班牙语、葡萄牙语、印地语、印度尼西亚语、俄语和简体中文。应用跟随平板的语言，Android 13 或更高版本可以只为此应用单独选择语言。译文由 AI 完成，尚未经母语者审校：欢迎指正。
- 四种布局、九种颜色主题（包括 Android 自身的主题）和三种文字大小。
- 主色可跟随主题、星期几（七种颜色可选）或大图。
- 屏幕顶部的快捷方式：十九个按钮可选，拖动即可排序。
- 固定在底部栏的应用。
- 每个栏目的顺序、名称和可见性，徽标的形状和大小，以及显示的文字。
- 服务状态页：应用是否已安装、目录是否已接收、播放跟踪是否已开启。

要打开设置，请点按屏幕顶部的设置按钮，或长按大图。

## 安装

需要 Android 11 或更高版本。仅针对运行 Android 15 的 Pixel C；在手机或其他平板上可能显示不正常。

### 使用 APK

1. 从仓库的“Releases”页面下载 APK。
2. 在平板上打开它，如果 Android 询问，请允许安装。
3. 打开 Night Owl Launcher：应用会主动提出成为你的主屏幕。你也可以稍后在“自定义”的“主屏幕和隐私”部分进行设置。

要恢复之前的主屏幕：Android 设置、应用、默认应用、主屏幕应用。

### 构建应用

项目使用 Java 编写，不使用 Gradle，也没有外部库。你需要 JDK（推荐 17）、带有 `android-35` 平台和 `build-tools` 的 Android SDK，以及 Bash（Windows 上使用 Git Bash）。

首先创建你自己的签名密钥，只需一次。把 `PASSWORD` 换成你的密码，并将密码保存在密钥旁边名为 `accueil-cle.mdp` 的文件中（git 会忽略这两个文件）：

```bash
keytool -genkeypair -keystore accueil-cle.jks -alias accueil -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass PASSWORD -keypass PASSWORD -dname "CN=Accueil"
```

然后构建：

```bash
export ANDROID_HOME=/path/to/the/sdk
./construire.sh
```

结果是 `NightOwlLauncher.apk`。请保管好密钥：没有它，就无法再更新已安装的应用。用其他密钥签名的 APK 无法替换“Releases”中的版本，需要先卸载后者。

### 添加 Discord Rich Presence

此模块是可选的。它使用 Discord 的 Social SDK，该 SDK 是专有软件，因此不在本仓库中。

1. 在 [Discord 开发者门户](https://discord.com/developers/applications)创建一个应用。在 OAuth2 中启用“Public Client”，并添加重定向 `discord-APPLICATION_ID:/authorize/callback`。
2. 在 `res/values/discord.xml` 中填写 `discord-APPLICATION_ID`，使用你自己的 ID。
3. 在应用页面启用 Social SDK，下载 C++ 版本，解压到项目根目录的 `discord/` 文件夹（git 会忽略它）。
4. 随 Android SDK 安装 NDK，然后运行 `./construire.sh`。

### 翻译

文字位于 `res/values/strings.xml`（英语，缺少某种语言时使用），以及每种语言各一个的 `res/values-xx/strings.xml`。要添加语言，请翻译该文件，在 `res/xml/langues.xml` 中声明该语言，并把 `langue` 文字设为其代码。代码中的名称和注释大多是法语。

## 权限

| 权限 | 用途 | 是否必需 |
|---|---|---|
| 互联网 | 接收热门内容、图片和天气 | 是 |
| 查看已安装的应用 | 显示抽屉并识别流媒体应用 | 是 |
| 精确闹钟 | 准时触发定时器和晚间提问 | 是 |
| 前台服务、音频播放 | 熄屏时保持放松模式，并在定时器结束时停止视频 | 是，仅在这些时刻使用 |
| 发送通知 | 显示放松模式的“停止”按钮 | 否，首次播放声音时请求 |
| 开机启动 | 重启后恢复定时器 | 是 |
| 修改安全设置 | 一键切换夜间模式 | 否，只能通过 `adb` 授予。没有它时，按钮会打开 Android 设置 |
| 通知使用权 | 获知正在播放的标题，用于“继续观看”和 Discord。Android 没有更小范围的权限。应用不会读取通知 | 否，默认关闭 |
| 无障碍 | 在视频上方显示“还在看吗？”并熄灭屏幕。此服务不接收屏幕内容 | 否，默认关闭 |
| 无障碍，第二项服务（测试版） | 读取 Netflix（首页和详情页）以及 Crunchyroll 和 Prime Video 播放器中的剧名和集数，因为它们不提供这些信息。不读取其他任何应用，隐私模式下不读取任何内容 | 否，默认关闭 |

最后三项需要在 Android 设置中手动授予。如果因为应用来自 APK 而被 Android 阻止，请打开应用信息页，点按右上角菜单，选择“允许受限制的设置”。

## 隐私

应用没有自己的账号、广告、分析工具，也没有自己的服务器。观看记录、片单、你提供的剧名以及未命名剧集的图片都在平板上加密，密钥绝不会离开平板。如果你关联了 Discord 账号，其访问权限也会加密。设置和收到的目录不加密。任何内容都不会进入 Android 备份。

应用会直接连接以下服务器，因此它们能看到你的 IP 地址：

| 服务器 | 发送的内容 | 时间 |
|---|---|---|
| OmniCatalogs 和 Streaming Catalogs（`*.baby-beamup.club`） | 所请求的平台。第二个是备用 | 打开主屏幕时，最多每 12 小时一次，或按你的要求 |
| Wikidata（`query.wikidata.org`） | 收到的标题的 IMDb ID 和应用语言。“继续观看”和“我的片单”中不在热门内容里的标题名称，以及用于 Discord 的当前标题 | 有新标题时，之后对仍不完整的标题每周一次。每次启动时每个标题一次，用于查找图片 |
| Cinemeta（`v3-cinemeta.strem.io`） | 大图中标题的 ID。Wikidata 找不到时，上述标题的名称。从屏幕读取或由你输入的 Netflix 剧名，然后是其 ID，用于修正集数 | 缺少年份和时长时。每次启动时每个标题一次，用于获取图片和季数 |
| Metahub（`images.metahub.space`） | 显示图片的标题的 ID | 显示时，之后图片会保存下来，按名称搜索的标题除外 |
| Twitch（`static-cdn.jtvnw.net`） | 你添加的频道名称 | 主屏幕可见时每两分钟一次。隐私模式下绝不发送 |
| Open-Meteo（`api.open-meteo.com`、`geocoding-api.open-meteo.com`） | 所选城市的坐标，或你搜索的名称 | 白天时钟，每 30 分钟一次。天气可以关闭 |
| Discord（`discord.com` 及其服务器） | 你的授权，然后是你使用的应用、设备类型（平板或手机）、经你允许的标题和进度，以及图片地址。Discord 自行从 PreMiD（`cdn.rcd.gg`）、GitHub 或 Metahub 下载图片。你也会显示为在线 | 仅在你关联账号后，在播放视频期间以及暂停后十分钟内 |
| Discord，用于好友（`discord.com`、`cdn.discordapp.com`） | 你的访问权限和所显示头像的地址。Discord 返回好友列表、他们的状态以及他们用 Night Owl 观看的内容，仅保存在内存中。所选好友的 ID 保留在设置中。你也会显示为在线 | 仅在你开启“查看我的好友”后，主屏幕可见时以及之后一分钟内。隐私模式下绝不发送 |
| 你添加的网页应用的网站 | 你输入的地址 | 添加时，以及之后为它打开“名称和图标”时 |
| 流媒体平台的网站，或你指定的网站 | 访问其首页 | 为它打开“名称和图标”时，或按你的要求。地址保留在平板上 |

初始城市是巴黎：可在“自定义”的“床上”标签页中更改。应用不会请求你的位置。

隐私模式会停止记录，但不会停止这些数据交换。当你打开一部电影时，其链接或标题会传给平台的应用。

## 已知限制

- 热门内容来自非官方的第三方服务。如果它们改变或停止，栏目将不再更新。
- 无论应用使用哪种语言，热门内容都来自法国。在 Wikidata 中没有译名的标题会保留收到的名称。
- 有些平台没有直达标题的链接。这时应用会在其起始页打开。
- 主屏幕无法看到你是否已登录某项服务，需要你自己标记。
- 播放跟踪取决于各平台向 Android 提供的信息。
- Firefox 并不总是提供网站名称。这时 Discord 会显示“Firefox”和标题，主屏幕也无法筛选网站。
- 在 Pixel C 上，只有在开发者选项中开启“停用 HW 叠加层”，夜间模式才有效。Android 每次重启都会忘记此设置。
- 定时器只是请求暂停：视频应用可能会忽略它。这时屏幕会在 Android 设定的时间后熄灭。
- 应用无法让 Android 真正的任务栏保持可见：底部的栏是仿制的。两者各有自己的应用列表，因为 Android 的列表只供其自带的主屏幕使用。
- 在 Android 12 上会请求定时器所需的闹钟权限，但尚未经过测试。

## 致谢

- 标题和热门内容：OmniCatalogs、Streaming Catalogs、Cinemeta 和 Metahub。
- 标题译名、简介和直达链接：[Wikidata](https://www.wikidata.org/)，CC0。
- 天气：[Open-Meteo](https://open-meteo.com/)，[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)。
- 字体：[Bricolage Grotesque](https://github.com/ateliertriay/bricolage) 和 [Instrument Sans](https://github.com/Instrument/instrument-sans)，[SIL Open Font License 1.1](../licences/OFL-1.1.txt)。
- “所有应用”按钮：Android Open Source Project，Launcher3，[Apache 2.0](../licences/Apache-2.0.txt)。
- 插画：为本项目绘制，由 `illustrations/` 文件夹中的脚本生成。

平台名称和徽标归其所有者所有，仅用于指代相应的应用。海报和电影图片在显示时加载，不包含在本仓库中。

## 许可证

代码、插画和徽标采用 [EUPL 1.2](../LICENSE)（欧盟公共许可证）。你可以使用、修改和再分发，包括商业用途。如果分发修改后的版本，请保留声明，公开其源代码，并继续使用 EUPL 或兼容的许可证。

字体和“所有应用”按钮保留各自的许可证，在致谢中列出并包含在 `licences/` 中。
