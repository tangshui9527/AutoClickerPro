# AutoClickerPro

一款 Android 自动点击器，基于无障碍服务实现，支持多步骤脚本录制与执行。

## 功能

- **点击** — 单击指定坐标，支持自定义等待时间
- **长按** — 长按指定坐标，可设置按压时长
- **滑动** — 从起点滑动到终点，带方向箭头连线预览
- **返回/Home** — 模拟系统按键
- **规则管理** — 创建、保存、编辑多条自动化规则
- **循环执行** — 支持无限循环或指定次数，可设置循环间隔
- **浮窗控制台** — 竖排控制面板，带序号准星定位
- **随机等待** — 每步可设置最小/最大等待时间，模拟人工操作

## 技术栈

- Kotlin + Android SDK 34
- AccessibilityService 执行手势
- 悬浮窗 (SYSTEM_ALERT_WINDOW) 控制面板
- ViewBinding
- Gson 持久化规则数据

## 要求

- Android 7.0+ (API 24)
- 需授予无障碍服务权限和悬浮窗权限

## 构建

```bash
./gradlew assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## License

MIT
