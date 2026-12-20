# 合并官方版的更新

社区版带着[官方版](https://github.com/realMisakaMikoto/junrei_navi)的完整提交历史，从 `ba1aa4f` 分出。源码目录和 `namespace` 仍是 `cn.anitabi.navigator`，只有安装后的包名不同，所以大多数更新可以直接合并。

## 第一次设置

```powershell
git remote add upstream https://github.com/realMisakaMikoto/junrei_navi.git
git remote set-url --push upstream DISABLED
git config remote.upstream.tagOpt --no-tags
```

不取官方版的标签：社区版的版本号从 `0.1.0` 开始，标签会撞名。

## 每次合并

```powershell
git fetch upstream
git switch -c merge-upstream
git merge upstream/main
```

### 预期的冲突

| 冲突的文件 | 怎么处理 |
| --- | --- |
| `backend/**` | 仍然删除。**但先看改了什么**，见下一节 |
| `data/network/backend/BackendApi.kt`、Firebase、遥测、`discoveryMeasurement` 相关文件 | 仍然删除 |
| `app/build.gradle.kts`、`build.gradle.kts` | 保留社区版的包名、版本号，不要加回 Firebase 和 Mapbox 令牌 |
| `strings.xml`、`WelcomeCopy`、`AppRelease.kt` 里的名字和地址 | 保留社区版的 |
| `AppContainer.kt`、`SettingsScreen.kt` | 合并新功能，保留社区版创建路线客户端和“服务与 Key”的部分 |
| `HomeMap.kt`、`MapLibreRuntime.kt`、`TourPlanner.kt` | 合并新功能，保留没填 Key 时的提示和从手机读取 Mapbox 令牌的部分 |
| `MapHomeScreenTest.kt`、`RoutingProvidersTest.kt` | 两边的用例都留下；路线测试用 `ScriptedRoutesApi`，不用 `BackendApi` |
| `README.md`、`PRIVACY.md`、`docs/**`、`.github/**` | 保留社区版的，需要时手动补上新功能的说明 |

删除的文件有改动时 Git 会报 `deleted by us`。看完改动后用 `git rm <文件>` 保持删除。

### 后端改了路线逻辑时

官方版的路线逻辑在后端（TypeScript），社区版的在应用里（Kotlin）。后端的修改不会自己过来，要手动移植：

```powershell
git diff ba1aa4f upstream/main -- backend/src
```

| 官方后端 | 社区版 `app/src/main/java/cn/anitabi/navigator/data/network/direct/` |
| --- | --- |
| `backend/src/amap/` | `AmapClient.kt`、`AmapMatrix.kt`、`AmapRouteAnswers.kt`、`AmapValues.kt` |
| `backend/src/google/` | `GoogleRoutesClient.kt`、`GoogleRouteAnswers.kt` |
| `backend/src/transitous/` | `TransitousClient.kt`、`TransitousAnswers.kt` |
| 近距离先查步行 | `DirectRoutesApi.kt` |

测试一起移植，它们在 `app/src/test/java/cn/anitabi/navigator/data/network/direct/`。移植后把上面命令里的起点换成这次合并到的官方提交，并更新本文件。

登录校验、共享额度账本、IP 限速和提前建立连接只属于服务器，不移植。

## 合并后检查

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

```powershell
bash .github/scripts/audit-source-secrets.sh
```

```powershell
bash .github/scripts/audit-apk.sh app/build/outputs/apk/debug/app-debug.apk
```

审计会拒绝官方后端地址、Firebase 和任何 Key，能发现合并时误带回来的东西。
