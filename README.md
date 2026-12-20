# 巡礼手帳 社区版（已并入官方版）

> **这个仓库已归档，不再更新，也没有发布过安装包。**
>
> 从 v0.5.0 起，[官方版巡礼手帳](https://github.com/realMisakaMikoto/junrei_navi)自己就能用你的 Key：打开“设置 → 路线服务”，选“自己的 Key”。也可以连接自己搭建的服务器。
>
> - 下载：[官方版 Releases](https://github.com/realMisakaMikoto/junrei_navi/releases/latest)
> - [申请自己的 Key](https://github.com/realMisakaMikoto/junrei_navi/blob/main/docs/KEYS.md)
> - [搭建自己的路线服务器](https://github.com/realMisakaMikoto/junrei_navi/blob/main/docs/SELF_HOST.md)
>
> 两个应用的数据不互通。装过社区版自测包的话，请在官方版里重新粘贴 Key，再卸载社区版。

以下是归档前的说明。

用 [Anitabi](https://anitabi.cn) 的巡礼数据做的第三方 Android 应用，和 Anitabi 官方没有隶属关系。

搜动画，挑巡礼点，生成步行、骑行、驾车或公交行程，并在应用里一路导航过去。

社区版由[巡礼手帳](https://github.com/realMisakaMikoto/junrei_navi)改成，区别只有一点：**没有项目服务器，用你自己的 Key**。路线和地图由手机直接向 Google、高德、Mapbox 和 Transitous 请求，用量和费用都算在你自己的账户上。两个应用的包名不同，可以同时安装，数据互不相通。

不想申请 Key 的话，请用[官方版](https://github.com/realMisakaMikoto/junrei_navi)。

## 下载

社区版没有发布过安装包，请下载[官方版](https://github.com/realMisakaMikoto/junrei_navi/releases/latest)。

支持 Android 8.0（API 26）及以上，需要 OpenGL ES 3.0。

## 要准备哪些 Key

| 用在哪里 | 服务 | 要不要 Key |
| --- | --- | --- |
| 地图底图 | Mapbox | 要，`pk.` 开头的公开令牌 |
| 中国大陆的全部路线 | 高德 Web 服务 | 要 |
| 日本的公交 | Transitous | 不要 |
| 其他所有路线 | Google Routes | 要，Google 会要求绑卡 |

只填你用得到的就行。没填的地区规划不了路线，但可以改用“用外部地图打开”，逐段交给高德地图或 Google 地图。

在“设置 → 服务与 Key”里粘贴、测试和删除 Key。申请步骤和建议的限制方法见 [Key 申请说明](docs/KEYS.md)。

## Key 和费用怎么保护

- Key 用 Android Keystore 加密后只存在这台手机，不进系统备份，也不写进日志。保存后界面上只显示末 4 位。每把 Key 只发给它所属的服务。
- Google 超出免费额度会收费，所以应用每月最多发 9,000 次路线和 9,000 个排序元素，到了就停，不自动继续。
- 这个计数只存在本机：重装后从零算起，也不知道别的手机用了多少。请同时在 Google 控制台设好每日上限。
- 高德用完免费次数会直接拒绝请求。Transitous 是志愿者运营的免费服务，每台手机每天最多查 200 次。

## 主要功能

- 用 Bangumi 搜动画，从 Anitabi 加载巡礼点和图片。
- 打开一部作品，地图只留它和同系列作品的点；也可以自己选几部作品固定显示。
- 多部作品同时选点，自动排序，规划步行、骑行、驾车或公交行程。
- 应用内语音导航，偏离道路路线后自动重算，锁屏和切到后台时用前台通知继续。
- 公交按站点、换乘和时刻显示时间线。
- 行程、顺序和进度保存在本机，离线也能看。

## 限制

- 起点和所有目的地要属于同一个路线地区：中国大陆不能和其他地区混在一个行程里，日本和日本以外的地点不能放进同一个公交行程。
- 高德公交不支持指定到达时间，也不支持筛选交通工具。
- 日本的部分私铁和地方巴士可能没有收录。查不到时会直说，不会把全程步行当作公交。
- 手机要能连上对应的服务。连不上 Google 的网络里，Google 路线不可用。

## 隐私

没有账号，没有统计，没有崩溃上报，也没有项目服务器。你的坐标和 IP 地址会直接发给所用的路线和地图服务，完整说明见[隐私说明](PRIVACY.md)。

## 文档

- [Key 申请说明](docs/KEYS.md)
- [构建和发布](docs/BUILD.md)
- [怎么合并官方版的更新](docs/UPSTREAM.md)
- [第三方服务、SDK 与数据署名](NOTICE.md)
- [安全策略](SECURITY.md)
- [GPL-3.0-or-later 许可证和 SDK 链接例外](LICENSE)

Bangumi、Anitabi、Mapbox、Google、高德和 Transitous 都是独立服务，本项目不保证它们可用，使用时要遵守它们各自的条款。
