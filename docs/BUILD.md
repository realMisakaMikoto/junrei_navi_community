# 构建和发布

## 环境

- JDK 17
- Android SDK Platform 37、Build-Tools 37.0.0、Platform-Tools

在项目根目录新建不提交的 `local.properties`：

```properties
sdk.dir=C:\\Users\\your-name\\AppData\\Local\\Android\\Sdk
```

Google、高德 Web 服务和 Mapbox 的 Key 都不在构建里，装好后在应用的“设置 → 服务与 Key”里填写，见 [Key 申请说明](KEYS.md)。

## 地区数据

应用用一份地区数据判断行程该用哪家路线服务，文件放在不提交的位置 `app/src/main/assets/approved_regions/territory_regions_v1.json`。它的再分发许可另有限制，所以不在仓库里。格式见[地区数据格式](REGION_DATA_FORMAT_v1.md)，来源和重建方法见[地区数据来源记录](REGION_DATA_PROVENANCE_v0.2.5.md)。

没有这个文件时，Debug 构建能编译、能看地图和选点，但所有路线规划都会停下并提示“没能判断这些地点所在的地区，路线没有查询”。Release 构建会直接拒绝。不要用测试数据或矩形代替。

## 高德定位（可选）

高德定位 SDK 用的是另一把 Key：`ANITABI_AMAP_API_KEY`，通过 Gradle 属性、环境变量或 `local.properties` 提供。它在高德控制台绑定包名 `cn.anitabi.navigator.community` 和签名证书的 SHA1，随安装包发布，和用户填写的 Web 服务 Key 无关。

没有它也能构建，这时高德定位关闭，只用手机系统和 Google 的定位。签名对不上时，设置里的“定位检查”会显示高德错误码 7。

## 构建 Debug 版

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

安装包在 `app\build\outputs\apk\debug\app-debug.apk`，可以和官方版同时安装。

## 正式签名

社区版用自己的 RSA-4096 签名密钥，和官方版无关。密钥要放在工作区外并离线备份：**丢了就不能再给已安装的用户更新。**

第一次发布前：

1. 生成密钥。命令会问密码和名字，自己填写：

   ```powershell
   keytool -genkeypair -v -keystore $HOME\junrei-community-release.jks -alias junrei-community -keyalg RSA -keysize 4096 -validity 36500
   ```

2. 查看证书的 SHA1（申请高德定位 Key 用）和 SHA-256：

   ```powershell
   keytool -list -v -keystore $HOME\junrei-community-release.jks -alias junrei-community
   ```

3. 把 SHA-256 去掉冒号、改成小写，写进 `.github/release-certificate.sha256` 并提交。证书指纹是公开信息。这个文件还是 `PENDING` 时，发布流程会停在签名核对。

本地构建签名包时，用环境变量或 Gradle 属性提供 `ANITABI_STORE_FILE`、`ANITABI_STORE_PASSWORD`、`ANITABI_KEY_ALIAS` 和 `ANITABI_KEY_PASSWORD`。

## GitHub Actions 发布

在仓库设置里新建名为 `release` 的 Environment，只允许 `main` 分支，并要求审核人批准，再填入：

| Secret | 内容 |
| --- | --- |
| `COMMUNITY_KEYSTORE_BASE64` | 签名密钥文件的 Base64 |
| `COMMUNITY_STORE_PASSWORD` | 密钥库密码 |
| `COMMUNITY_KEY_ALIAS` | 密钥别名 |
| `COMMUNITY_KEY_PASSWORD` | 密钥密码 |
| `COMMUNITY_REGION_DATA_URL` | 地区数据的 HTTPS 地址，不能有重定向 |
| `COMMUNITY_REGION_DATA_BEARER_TOKEN` | 下载地址要求时才填 |
| `COMMUNITY_REGION_DATA_SHA256` | 地区数据文件的 SHA-256 |
| `COMMUNITY_AMAP_LOCATION_KEY` | 高德定位的 Android Key，可以不填 |

发布步骤见[发布检查清单](RELEASE_CHECKLIST.md)。
