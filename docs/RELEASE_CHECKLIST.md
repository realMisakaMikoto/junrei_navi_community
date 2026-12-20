# 发布检查清单

## 第一次发布前

- [ ] 仓库外保存的地区数据许可也覆盖社区版安装包。**没有确认就不发布。**
- [ ] 社区版签名密钥已生成并离线备份，证书 SHA-256 写进 `.github/release-certificate.sha256`。
- [ ] 已为 `cn.anitabi.navigator.community` 和新证书申请高德定位 Key，或决定不带高德定位。
- [ ] GitHub 的 `release` 环境只允许 `main`，需要审核，Secrets 已填好（见[构建说明](BUILD.md)）。
- [ ] 维护者 GitHub 账号开启了双重验证。
- [ ] 已告诉 Transitous 维护者请求会由用户的手机直接发出，并更新[使用记录](TRANSITOUS_CONTACT_RECORD.md)。

## 每次发布

- [ ] `versionName` 是 `X.Y.Z`，`versionCode` 比上一个公开版本大。
- [ ] 发布说明在 `docs/releases/vX.Y.Z.md`，开头不是 `DRAFT`。
- [ ] CI 全部通过，包括两个模拟器。
- [ ] 重新看过 <https://transitous.org/api/>，用法仍符合要求。
- [ ] [Key 申请说明](KEYS.md)里的额度和步骤仍然正确。

用自己的 Key 在真机上：

- [ ] 高德：同城公交、步行、驾车各一条。
- [ ] Google：日本步行或驾车一条，港澳台或海外公交一条。
- [ ] Transitous：日本公交一条，包含一段短步行。
- [ ] 不填 Key、填错 Key、断网：每种都有清楚的提示；前两种可以改用外部地图。
- [ ] 换掉或删除 Mapbox Key 后，地图马上跟着变。
- [ ] “服务与 Key”里的本月用量随查询增加。
- [ ] 中国大陆和日本各取一个点，和 anitabi.cn 网页对比，落在同一建筑上。
- [ ] 官方版和社区版同时安装，行程、更新和通知互不影响。

## 发布

1. 在 `main` 上打标签 `vX.Y.Z` 并推送。
2. 从 `main` 手动运行 “Signed APK Release”，填入标签。流程会核对标签和版本号、恢复并校验地区数据、跑测试、签名构建、审计内容和签名，最后创建 Release。
3. 发布后 “Release APK Compatibility” 会在两个模拟器上安装并启动。

## 发布后

- [ ] 附件名正好是 `junrei-navi-community-vX.Y.Z.apk`，GitHub 显示的 SHA-256 和 `.sha256` 文件一致。
- [ ] 发布标为 Latest，不是草稿或预发布。已安装的应用按[自动更新](APP_UPDATE.md)里的规则找到它。
- [ ] 从第二个版本起：在模拟器上装上一个版本，打开后能自己下载并弹出系统安装，行程和 Key 都还在。
