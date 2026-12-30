# 简屏 · JianPing

适配夏普 LCD-65SU560A 的轻量电视桌面，支持 Android 4.4.2 和方向键遥控器。首页默认放置央视频、云视听小电视和 Kodi，保留应用原图标。空闲时卡片淡出，显示随杭州天气与日月变化的西湖。

**[下载 1.2.2 APK](https://github.com/EOE0102/JianPing/releases/download/v1.2.2/JianPing-1.2.2.apk)**　·　[版本记录](https://github.com/EOE0102/JianPing/releases/tag/v1.2.2)　·　[遥控器和真机验收](docs/TV.md)

![简屏主页与月相图标，示例天气](docs/images/lake_range.png)

## 三潭印月试用版

目前完成第一景。保俶塔、临水亭、垂柳和远岸灯影围出湖面，摇橹船缓慢经过，赏景时偶尔有金色龙船驶入。其余九景等待真机体验确认。下图为桌面端绘图预览，天气和日期为样例。

![三潭印月与夜航龙船](docs/images/lake_boat.png)

| 入口 | 遥控器操作 |
| --- | --- |
| 首页 | 左右选择，确定打开应用。向上进入赏景，向下进入桌面选项 |
| 手动赏景 | 上下切换经典景色与今日杭州，确定切换提示，返回恢复首页 |
| 自动赏景 | 首次按方向键或确定只唤醒控件，第二次才操作 |
| 赏景与显示 | 设置空闲等待、时钟淡显、天气温度和动效。调整温度时可预览实际显示 |
| 主页与开机 | 菜单键进入。可分别关闭 Home 监听、即时主页和开机自动打开 |

夏普原厂桌面仍保留。即时主页利用 Android 4.4 上的悬浮窗口响应 Home，再交给完整主页。此应用不需要 Root 或 ADB，不刷写固件，不删除系统软件。

## 本地构建

请在仓库根目录执行构建。应用包名 `local.simplehomelite`，版本 1.2.2，版本号 124，最低 API 19。Windows 环境实测使用 PowerShell 7、Temurin JDK 25、Android SDK Platform 19 和 35、Build Tools 35.0.0。

```powershell
pwsh.exe -NoProfile -File .\Build.ps1
```

脚本可从 ANDROID_HOME、ANDROID_SDK_ROOT、PATH 中的 adb 或系统默认目录查找 Android SDK。也可用 `-Sdk` 指定安装目录，或在本机未跟踪的 `local.properties` 中填写 `sdk.dir`。

脚本先校验图标，运行 JVM 测试，在临时目录生成日夜素材与预览，再针对 API 19 编译、签名、验证对齐。第一行 `Build folder` 指向本次构建目录，产物为 `SimpleHomeLite.apk`。构建所用的 `javac`、`java`、`keytool` 和 `jar` 需要在 PATH 中。

**覆盖更新依赖原签名。** 本机签名存放在仓库外的 `%LOCALAPPDATA%\SharpSimpleHomeLite\Signing`，口令由当前 Windows 用户的 DPAPI 保护。全新环境首次构建将生成独立签名，不能直接覆盖电视已安装的原签名版本。Git 克隆不包含签名备份。

| 路径 | 内容 |
| --- | --- |
| `src/local/simplehomelite/` | 主页、按键、天气、天空、山水和动效；龙舟绘制代码仅在构建时生成贴图 |
| `tests/local/simplehomelite/` | 测试与桌面端预览生成器 |
| `icons/` | 默认三个应用的图标与 SHA-256 核对清单，图标权利归各自权利人 |
| `docs/` | 安装说明和使用样例 |
| `dist/`、`backups/` | 本地安装包、演示和回退包，已从 Git 排除。安装包在 GitHub Releases |

## 隐私与网络请求

- 天气功能使用杭州固定城市坐标。请求发往 Open-Meteo、WMO 或 NOAA，服务方能看到正常网络连接产生的 IP 等信息。
- 简屏使用本机应用列表来显示快捷方式。即时主页会用到悬浮窗，可在「主页与开机」关闭。
- 这是个人开发的第三方桌面。示例图片使用演示数据。预置应用图标归相应权利人所有。

## 气象来源

[Open-Meteo](https://open-meteo.com/en/docs) 数据按 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 做取整、中文翻译与场景渲染。日温度范围可由 [WMO 世界天气信息服务](https://worldweather.wmo.int/en/json/556_en.json) 补充。备用数据来自 NOAA 的[萧山机场观测](https://tgftp.nws.noaa.gov/data/observations/metar/stations/ZSHC.TXT)和[航空预报](https://tgftp.nws.noaa.gov/data/forecasts/taf/stations/ZSHC.TXT)。地点固定杭州，无需定位权限。
