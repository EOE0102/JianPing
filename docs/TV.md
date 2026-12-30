# 简屏 1.2.2 试用与恢复

## 安装更新

从[发布页](https://github.com/EOE0102/JianPing/releases/tag/v1.2.2)下载 `JianPing-1.2.2.apk`。核对 SHA-256 后，可用电视应用管家的远程安装页在同一局域网内传送。电视提示时选择更新，完成后选打开并退出远程安装页。覆盖升级请保留应用数据。

```powershell
Get-FileHash -Algorithm SHA256 -LiteralPath .\JianPing-1.2.2.apk
```

- 文件大小 410710 字节
- SHA-256 为 `d0c51ce6888d40b4af8a2b3ab399b7c80c74e1729539e73c53976f7a748910d6`
- 签名证书 SHA-256 为 `ddebbe49085c43d5bf050eb1c6fb83007b859ddb10606d5fcd4fe6eedcf66cbb`

## 真机核对

1. 菜单键查看版本和「主页与开机」。核对常用应用顺序、即时主页和开机等待时间。待机唤醒与冷启动分别测试。
2. 在 Kodi 中按 Home，记录即时主页绘制、获焦和完整主页绘制耗时。连续测试时留意焦点能否直接移动、是否误打开应用。
3. 主页按 ↓，向右选择「赏景与显示」。切换当前、今日最低至最高、当前与今日范围、隐藏气温。主页地点统一显示杭州，设置页保留数据来源。机场观测与西湖边可能有差异。缺少杭州当日有效高低温时，查看页面顶部的诊断。
4. 主页按 ↑ 进入经典赏景。等约 3 分钟，龙船从右边驶入，约 96 秒横越湖面，每 9 分钟一趟。切换景色会重新计时。日期旁的月相按实际时间计算，经典景色保留满月。
5. 自动赏景可先选 30 秒，测试一次按键唤回。默认时钟淡显至约 39% 不透明度。默认动效目标 30 帧，高帧档上限 60 帧。实际帧率看设置页的「最近绘制」。遇到卡顿可调省电或关闭动效。

![显示设置与温度切换样例](images/lake_options.png)

![日间预览](images/lake_boat_day.png)

## 回退

可先切回原版山色或关闭动效。选择「回到夏普桌面」可关闭 Home 和开机自动打开。发布附件只含当前版本。升级前请自行保留原安装包和设置记录。覆盖安装要求签名一致，且安装包版本号不能低于已安装版本。

## 画面参考

[三潭印月远望杭州](https://commons.wikimedia.org/wiki/File:2014.11.21.114955_View_City_Three_Pools_Mirroring_the_Moon_Xihu_Hangzhou.jpg)、[西湖夜景](https://commons.wikimedia.org/wiki/File:2014.11.21.190352_Nightview_Xihu_Hangzhou.jpg)、[杭州网荃桡号与游船文化](https://hznews.hangzhou.com.cn/wghz/content/2024-03/04/content_8696313.htm)。程序以插画方式重新组织景物与比例，实景照片未打包。
