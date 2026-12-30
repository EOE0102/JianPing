# 简屏 · JianPing

一款面向电视遥控器的轻量桌面。把常用应用放在手边，闲下来看看西湖。官方版免费、无广告。原型设备为夏普 LCD-65SU560A，最低 Android 4.4（API 19）。

**当前源码为 1.4.0 模拟器试用版**，尚待电视真机验收。[杭州图鉴与遥控器指南](docs/hangzhou/trial-1.4.md) · [1.3 使用与验收](docs/TV.md)

[下载已发布的 1.2.2](https://github.com/EOE0102/JianPing/releases/tag/v1.2.2) · [对应版本的操作与联网说明](https://github.com/EOE0102/JianPing/blob/v1.2.2/README.md)。该版本仅提供三潭印月。

## 1.4 新增的湖上故事

| 中秋 · 月入三潭 | 白蛇传 · 断桥重逢 | 元宵 · 灯下猜谜 |
| --- | --- | --- |
| ![小舟划过月影](docs/images/story-moon.png) | ![许仙和白娘子在桥顶相遇](docs/images/story-bridge.png) | ![水榭下的兔灯和谜笺](docs/images/story-lantern.png) |

以上是 1.4 开发期间的模拟器截图。按菜单键进入「西湖与赏景 → 彩蛋管理 → 打开杭州图鉴」，全年可点播。节日自动播放只在简屏可见时触发，可调整时段、间隔和每日次数。

## 西湖三景

| 三潭印月 | 断桥残雪 | 曲院风荷 |
| --- | --- | --- |
| ![三潭印月](docs/images/moon.png) | ![断桥残雪](docs/images/bridge.png) | ![曲院风荷](docs/images/lotus.png) |
| 秋月下的塔影、灯火与摇橹船 | 雪后长堤与完整的石拱桥 | 夏日荷塘与临水亭 |

上图为 1.3 的模拟器经典赏景画面。1.4 调整了断桥石栏与接岸，加入三景故事、12 个节日短景及二十四节气。实况模式用当地时间、经纬度与天气描绘西湖，景观和日月位置经过艺术化处理。另七景待模拟器和真机验收后再开发。

| 入口 | 遥控器操作 |
| --- | --- |
| 常用应用 | 左右选择，确定打开。按 ↓ 进入快捷栏，按 ↑ 进入赏景 |
| 快捷栏 | 全部应用、编辑常用、简屏设置、电视设置、打开原桌面。节日可见杭州图鉴。再按 ↓ 编辑顺序和显隐，按 ↑ 或返回恢复原焦点 |
| 手动赏景 | 左右换景，上下切换经典与实况，确定切换提示，返回退出 |
| 自动赏景 | 仅在简屏主页空闲时进入。首次方向键或确定只唤醒 |
| 菜单键 | 打开简屏设置。外观和选景支持左右试调、确定保存、返回撤销 |

默认提供央视频、云视听小电视、Kodi 三个快捷入口，应用需自行安装。首次安装时 Home 监听与开机自动打开均关闭。可在「主页键与开机」中设置。Android 4.4 的即时主页采用可关闭的短时悬浮窗，不改系统默认桌面。无须 Root、ADB 或刷机。

## 本地构建

请在仓库根目录执行构建。应用包名 `local.simplehomelite`，版本 1.4.0，版本号 140，最低 API 19。Windows 环境实测使用 PowerShell 7、Temurin JDK 25、Android SDK Platform 19 和 35、Build Tools 35.0.0。

```powershell
pwsh.exe -NoProfile -File .\Build.ps1
```

默认构建适合旧款电视与 ARM 模拟器的 armeabi-v7a 包。其他架构可以指定 `-WeatherAbi universal`，通用包体积会更大。首次构建会从 Maven Central 获取 Conscrypt Android 2.5.3 并核对 SHA-256，离线复建可复用 `build/deps/` 中的相同文件。

脚本可从 ANDROID_HOME、ANDROID_SDK_ROOT、PATH 中的 adb 或系统默认目录查找 Android SDK。也可用 `-Sdk` 指定安装目录，或在本机未跟踪的 `local.properties` 中填写 `sdk.dir`。

脚本先校验图标，运行 JVM 测试，在临时目录生成日夜素材与预览，再针对 API 19 编译、签名、验证对齐。第一行 `Build folder` 指向本次构建目录，产物为 `SimpleHomeLite.apk`。构建所用的 `javac`、`java`、`keytool` 和 `jar` 需要在 PATH 中。

**覆盖更新依赖原签名。** 本机签名存放在仓库外的 `%LOCALAPPDATA%\SharpSimpleHomeLite\Signing`，口令由当前 Windows 用户的 DPAPI 保护。全新环境首次构建将生成独立签名，不能直接覆盖电视已安装的原签名版本。Git 克隆不包含签名备份。

| 路径 | 内容 |
| --- | --- |
| `src/local/simplehomelite/` | 主页、按键、天气、天空、山水和动效；龙舟绘制代码仅在构建时生成贴图 |
| `tests/local/simplehomelite/` | 测试与桌面端预览生成器 |
| `icons/` | 默认三个应用的图标与 SHA-256 核对清单，图标权利归各自权利人 |
| `docs/` | 安装说明和使用样例 |
| `dist/`、`backups/` | 本地安装包、演示和回退包，已从 Git 排除。公开发行包另见 GitHub Releases |

## 隐私、数据与许可

- 首次使用和从 1.2.2 升级时均不自动选城。离线展示经典西湖。主动提交联网搜索时会发送地名，确认城市后按坐标和时区查询天气。清除地点后停止后续查询。无需定位权限，应用列表和偏好留在设备上。
- 离线地区来自 [GeoNames](https://www.geonames.org/)，保留了中国大陆省市区县和全球主要城市。经整理压缩后随安装包提供，部分区划可能为旧称。[来源与快照](assets/places.txt) · [生成脚本](tools/build_places.py)
- [Open-Meteo](https://open-meteo.com/en/docs) 提供天气和联网地名搜索。天气和地名按 [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) 做筛选、中文整理、取整与场景渲染。免费托管接口有[非商业与用量限制](https://open-meteo.com/en/terms)，商业发行需另行取得适用授权、更换数据源或关闭该服务。
- 原创部分采用 [MITNC-1.1](LICENSE)（LicenseRef-MITNC-1.1），符合许可条件的第三方可商用。应用图标、商标、数据及第三方组件各自保留原权利。简屏与应用和电视厂商无隶属关系。[使用说明与署名](assets/NOTICE.txt) · [Conscrypt 及所含组件](assets/Conscrypt-NOTICES.txt)
