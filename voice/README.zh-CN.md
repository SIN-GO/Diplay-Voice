# DiPlay Voice · 小派语音

面向安卓车机的中文语音启动器。由 SIN-GO 在 [DiPlay](https://github.com/shihabal3amri/DiPlay) 上独立开发。与比亚迪、Apple、OpenAI 无隶属关系。

## 宋 PLUS 首次使用

目标车辆为 2021 款比亚迪宋 PLUS 旗舰款混动，系统 13.1.22.2406105.1，硬件 V03.E02.00.04.03。该信息来自车主，尚未实车验收，不能从版本号推断 Android API 等级。独立助手要求 Android 7.0 及以上。

1. 停车后保留已能连接 iPhone 的原版 DiPlay。只安装 [预发布页](https://github.com/SIN-GO/DiPlay/releases/tag/v0.1.0-alpha.1) 的小派语音 APK。不要覆盖原版。
2. 打开小派语音，在文字框输入“打开投屏”并点执行。若未找到应用，检查原版包名和车机启动限制。
3. 点击“开始离线监听”，允许录音，待显示正在监听后连说“你好小派，打开投屏”。首用需要解压模型，请留出 250 MB 可用空间。每次识别一条带唤醒词的口令后停止录音。
4. 可选“下次打开小派时自动监听”。如果原车语音助手支持启动第三方应用，可试试让它打开“小派语音”，再说口令。支持画中画的车机可主动开启 15 分钟小窗，关闭小窗即结束。普通模式 60 秒。应用完全关闭后不会监听，也不会随车自动启动。
5. 电话、Siri 或微信需要麦克风时请先停止监听。不要在驾驶中配置或测试。

| 连说“你好小派”后接 | 行为 |
| --- | --- |
| 打开投屏、打开车联、打开迪派 | 启动 DiPlay。中文模型优先使用“打开投屏” |
| 打开高德地图、打开网易云音乐、打开微信 | 启动车机本地应用，要求事先安装 |
| 返回车机主页、停止监听 | 回到安卓桌面或停止录音 |
| 打开苹果助手、打开手机应用 | 仅集成版，连接后尝试唤起 Siri，等提示后另说需求 |
| 播放音乐、暂停音乐、上一首、下一首 | 仅集成版，通过已有 CarPlay 会话发送媒体按键 |

独立版包名 `com.singo.diplay.voice`。按顺序查找 `com.shihab.diplay`、`com.shilapi.xcertplay`、`com.shihab.diplay.hudtest`。集成版使用上游 mobile 调试包，单独提供语音入口。源码构建默认缺少上游外置配件认证材料，不保证建立 CarPlay 会话。请勿在公开仓库上传身份材料或签名密钥。两个版本只需选装一个助手。

## 能力和隐私

初版参考 [Skydive](https://openai.com/zh-Hans-CN/index/meet-skydive/) 的自然语言交互。Skydive 通过实时屏幕视频、音频 token 和执行反馈持续调整操作。这里使用本机 Vosk 解码、唤醒短语、固定指令表和 Android Intent。没有录屏、全桌面智能体或点击 iPhone 图标的能力。Siri 是否能完成某个应用的请求取决于手机和 CarPlay 支持。

语音助手默认不上传录音，不保存音频文件。联网解析仅在点击“智能解析”、输入可信的 HTTPS Chat Completions 地址、模型及可选密钥并确认后发送文字。返回结果必须是支持的动作名，再确认才执行。密钥不写入偏好设置。测试时请使用短期、限额的密钥，不要把密钥写进 Git。

## 开发与版本

使用 JDK 25、Android SDK 37.0 和上游工作流指定的构建工具。按 [.github/workflows/voice.yml](../.github/workflows/voice.yml) 中 Prepare offline Mandarin model 步骤下载并校验模型，将含 uuid 的 cn 目录分别放入 voice 和 common 的 src/main/assets 下。缺少模型时仅文字入口可用。

```sh
./gradlew :voice:testDebugUnitTest :voice:lintDebug :voice:assembleDebug
./gradlew :shared:testDebugUnitTest :common:testDebugUnitTest :home:testDebugUnitTest \
  :mobile:lintDebug :home:lintDebug :maphost:lintDebug \
  :mobile:assembleDebug :home:assembleDebug :maphost:assembleDebug
```

main 保存发布版本，develop 用于整合，feature/voice 用于当前开发。同步上游后先跑检查，再递增 versionCode 和 versionName，创建 v 开头的 Git 标签，上传同一提交的 APK、校验值和发布说明。Alpha 使用 CI 调试签名，下一次构建可能需要卸载旧助手后安装。正式版需使用持久、私有的发布密钥。

## 实车验收记录（待测）

- 停车、断网，分别从未启动、已启动和后台状态各试 10 次，记录唤起次数、错误应用和等待时间。
- 试说“不要打开投屏”，检查无唤醒词、否定词和播放音乐时的误触发。
- 对比有线、无线 CarPlay，验证通话、Siri、微信录音能否在停止监听后正常占用麦克风。
- 分别检查原车助手、悬浮小窗、方向盘按键和系统休眠恢复。记录 Android API、应用版本、错误提示，不要分享设备标识或个人录音。

## 许可

本分支按上游 [GPL-3.0](../LICENSE) 发布。Vosk Android 0.3.47 和 [vosk-model-small-cn-0.22](https://alphacephei.com/vosk/models) 来自 Alpha Cephei，采用 [Apache-2.0](LICENSE-Apache-2.0.txt)。JNA 5.13.0 按 [Apache-2.0 选项](https://github.com/java-native-access/jna/blob/5.13.0/LICENSE) 使用。模型从原站下载，未训练或修改权重。Piper 仅在 CI 中生成测试音频。
