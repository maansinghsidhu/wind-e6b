# 隐私政策 — WindE6B

**生效日期：** 2026年12月28日  
**开发者：** Northfield Software LTD (Maani Singh)  
**地址：** 89 Queens Head Road, Birmingham, UK  
**联系邮箱：** maanindersinghsidhu@gmail.com  

## 1. 离线优先运行与本地存储
WindE6B 的所有 E6B 风三角计算、跑道侧风分解、ISA 密度/气压高度数学计算以及 ICAO METAR/TAF 解码均在您的设备本地 100% 运行。飞机档案、航行日志航段以及解码后的 METAR 历史记录均存储在您设备上的本地 Room 数据库和 DataStore 首选项中。

## 2. 可选云同步与 Google 登录
使用 Google 登录完全是可选的。如果您选择登录以在多台设备之间同步飞机档案和航行日志，WindE6B 将使用 Google Credential Manager 和 Firebase Authentication（Identity Platform 租户 `wind-e6b-arzxg`）将您的飞行规划记录仅存储在您专属的私有 Cloud Firestore 路径（`/users/{uid}/...`）中。

## 3. 可选 AI 飞行前简报员
当您触发 Pro AI 飞行前气象与口试简报员时，您粘贴的 METAR/TAF 字符串和航线摘要将发送至 Firebase AI Logic（`gemini-2.5-flash`），仅用于生成气象风险摘要和口试备考问题。不会传输任何个人标识符或位置遥测数据。

## 4. 权限与广告
WindE6B 请求零敏感运行时权限（无位置、相机、麦克风或联系人访问权限），且不展示任何广告或第三方广告跟踪器。

## 5. 数据删除
您随时可以在应用内删除本地航段和档案、在设置中登出，或通过联系 `maanindersinghsidhu@gmail.com` 请求删除已同步的云端数据。
