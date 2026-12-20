# 第三方服务、SDK、数据与署名

社区版由[巡礼手帳](https://github.com/realMisakaMikoto/junrei_navi)修改而来，自有代码采用 GPL-3.0-or-later，并附 `LICENSE` 末尾的 SDK 链接例外。该例外不改变任何第三方组件、服务或数据的许可与条款。

## 地图

- 底图：[Mapbox](https://www.mapbox.com/) 矢量瓦片 `mapbox-streets-v8`，以及 Mapbox 的字体与图标服务，使用用户自己的令牌。地图上始终显示「© Mapbox © OpenStreetMap」署名。
- 地图数据：© [OpenStreetMap](https://www.openstreetmap.org/copyright) 贡献者，ODbL 许可，经 Mapbox 处理后提供。
- 渲染：[MapLibre Native for Android](https://github.com/maplibre/maplibre-native)，BSD 2-Clause 许可。

## 路线

应用直接调用以下服务，Google 和高德使用用户自己的 Key。

- 中国大陆路线、公交与坐标转换：[高德 Web 服务 API](https://lbs.amap.com/api/webservice/summary/)。结果在手机上从 GCJ-02 换算为 WGS-84，界面标注「路线来自高德地图」。
- 日本公共交通：[Transitous](https://transitous.org/)，使用其公开的 MOTIS 路由 API。公交数据来自各运营方和社区公开的时刻表，许可各不相同；界面标注「公共交通数据：Transitous 及其开放数据来源 · transitous.org」。使用方式见 [Transitous 使用记录](docs/TRANSITOUS_CONTACT_RECORD.md)。
- 其他地区：[Google Routes API](https://developers.google.com/maps/documentation/routes)。界面保留 Google 署名。

## SDK

- [高德 Android 定位 SDK](https://lbs.amap.com/api/android-location-sdk/summary)：只在中国大陆并经用户同意后使用。
- [Google Play 服务融合定位](https://developers.google.com/location-context/fused-location-provider)：手机带有 Google Play 服务时使用。

两者都是专有软件，链接它们依据 `LICENSE` 末尾的例外。

## 其他服务与数据

- 动漫元数据和作品之间的关联：[Bangumi API](https://bangumi.github.io/api/)。
- 巡礼点与截图：[Anitabi API](https://github.com/anitabi/anitabi.cn-document/blob/main/api.md)，仅用于非商业用途；数据采用 CC BY-NC-SA 4.0。应用保留截图的 `origin` 与 `originURL`，只缓存用户实际访问的数据。
- 日本国界判定：[Natural Earth](https://www.naturalearthdata.com/) 1:10m Admin-0 Countries v5.1.1，公共领域，来源与校验值见资产目录内的 `NOTICE.txt`。
- 路线地区判定：天地图行政区划数据（审图号 GS（2024）0650号）和日本国土地理院 Global Map Japan，见[地区数据来源记录](docs/REGION_DATA_PROVENANCE_v0.2.5.md)。

以上均为独立服务，不由本项目运营，也不由本项目保证可用性。
