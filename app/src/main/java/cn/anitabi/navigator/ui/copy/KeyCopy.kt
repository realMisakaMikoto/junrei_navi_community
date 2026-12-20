package cn.anitabi.navigator.ui.copy

import cn.anitabi.navigator.core.model.MapProvider
import cn.anitabi.navigator.data.network.ApiException
import cn.anitabi.navigator.data.network.KeyProblem
import cn.anitabi.navigator.security.KeyFormatProblem
import cn.anitabi.navigator.security.KeyService

/** The page for the user's own keys, and everything the app says when a key or its allowance stops a route. */
object KeyCopy {
    const val TITLE = "服务与 Key"
    const val INTRO = "路线和地图由这台手机直接向下面的服务请求，用的是你自己申请的 Key"
    const val PRIVACY = "Key 加密后只存在这台手机，只会发给它所属的服务"
    const val TRANSITOUS = "Transitous"
    const val TRANSITOUS_USE = "日本的公交，不用填 Key"

    const val KEY = "Key"
    const val READING = "正在读取"
    const val EMPTY = "没有填写"
    const val PASTE = "粘贴 Key"
    const val REPLACE = "粘贴新的 Key"
    const val TEST = "测试"
    const val TESTING = "正在测试"
    const val DELETE = "删除"
    const val HOW_TO = "怎么申请"

    const val SAVED = "已保存，可以测试一下"
    const val WORKS = "这把 Key 可以用"
    const val SAVE_FAILED = "这台手机没能保存 Key，请再试一次"
    const val NOTHING_COPIED = "还没有复制 Key，请先在申请页面复制"
    const val NOT_A_KEY = "复制的内容不像 Key，请重新复制"
    const val SECRET_TOKEN = "这是 sk. 开头的私密令牌，请改用 pk. 开头的公开令牌"
    const val OTHER_SERVICE = "这是另一家服务的 Key，请粘贴到它自己的位置"
    const val NOT_A_TOKEN = "Mapbox 令牌以 pk. 开头，请重新复制"

    const val ROUTES_USED = "本月路线"
    const val MATRIX_USED = "本月排序"
    const val TRANSITOUS_USED = "今天查询"
    const val USAGE_NOTE = "到了上限就停，不会自动继续；重装应用后从零算起，建议同时在 Google 控制台设上限"

    const val DELETE_BODY = "删除后这里的服务就不能用了，再用时要重新粘贴"
    const val KEEP = "保留"

    const val WELCOME = "路线和地图要用你自己申请的 Key，也可以以后在设置里填"
    const val MAP_EMPTY = "填写 Mapbox Key 后才有地图"
    const val FILL_IN = "去填写"

    const val QUOTA_GOOGLE = "Google 路线到了用量上限，每月上限下个月初恢复，你在控制台设的每日上限第二天恢复"
    const val QUOTA_AMAP = "高德 Key 的免费次数用完了，恢复时间请看高德控制台"
    const val QUOTA_TRANSITOUS = "这台手机今天查日本公交的次数用完了，请明天再试"

    fun name(service: KeyService): String = when (service) {
        KeyService.GOOGLE -> "Google"
        KeyService.AMAP -> "高德"
        KeyService.MAPBOX -> "Mapbox"
    }

    /** Latin names keep a space from the Chinese words before them. */
    private fun inSentence(service: KeyService): String = if (service == KeyService.AMAP) name(service) else " ${name(service)}"

    fun use(service: KeyService): String = when (service) {
        KeyService.GOOGLE -> "中国大陆以外的路线，日本的公交除外"
        KeyService.AMAP -> "中国大陆的路线"
        KeyService.MAPBOX -> "地图底图，填 pk. 开头的公开令牌"
    }

    fun filled(tail: String) = "已填写，末尾 $tail"
    fun used(count: Int, limit: Int) = "$count/$limit 次"
    fun deleteTitle(service: KeyService) = "删除${inSentence(service)} Key 吗"
    fun unreachable(service: KeyService) = "连不上${inSentence(service)}，请检查网络后再试"
    fun missing(service: KeyService) = "还没有填写${inSentence(service)} Key，请到设置的“$TITLE”里填写"

    fun rejected(service: KeyService, problem: KeyProblem): String = when (problem) {
        KeyProblem.INVALID -> "${name(service)} Key 不对或已作废，请重新粘贴"
        KeyProblem.SIGNATURE -> "${name(service)} Key 开了数字签名，请在控制台关掉"
        KeyProblem.WRONG_KIND -> "这把${inSentence(service)} Key 的类型不对，请重新添加一把，选“Web服务”，不要选“Web端(JS API)”"
        KeyProblem.NOT_ENABLED -> when (service) {
            KeyService.GOOGLE -> "这把 Google Key 还不能用 Routes API，请在控制台开通，并检查 Key 的 API 限制"
            else -> "这把${inSentence(service)} Key 没有这项服务的权限，请在控制台检查"
        }
        KeyProblem.RESTRICTED -> when (service) {
            KeyService.AMAP -> "高德 Key 设了 IP 白名单，请在控制台清空"
            else -> "${name(service)} Key 限制了来源，请在控制台把应用限制改成“无”"
        }
        KeyProblem.BILLING -> "${name(service)} 项目还没有开通结算，请在控制台开通"
    }

    fun refused(problem: KeyFormatProblem): String = when (problem) {
        KeyFormatProblem.NOT_A_KEY -> NOT_A_KEY
        KeyFormatProblem.SECRET_MAPBOX_TOKEN -> SECRET_TOKEN
        KeyFormatProblem.NOT_A_MAPBOX_TOKEN -> NOT_A_TOKEN
        KeyFormatProblem.OTHER_SERVICE -> OTHER_SERVICE
    }
}

/** What to say when a key or its allowance stopped a request; null when it was something else. */
internal fun keyFailureMessage(throwable: Throwable): String? = when (throwable) {
    is ApiException.KeyMissing -> KeyCopy.missing(throwable.service)
    is ApiException.KeyRejected -> KeyCopy.rejected(throwable.service, throwable.problem)
    is ApiException.QuotaExhausted -> when (throwable.provider) {
        MapProvider.GOOGLE -> KeyCopy.QUOTA_GOOGLE
        MapProvider.AMAP -> KeyCopy.QUOTA_AMAP
        MapProvider.TRANSITOUS -> KeyCopy.QUOTA_TRANSITOUS
        null -> RouteErrorCopy.QUOTA
    }
    else -> null
}

/** What the test of a key says when it did not pass. */
internal fun keyTestMessage(service: KeyService, throwable: Throwable): String = keyFailureMessage(throwable) ?: when (throwable) {
    is ApiException.Network -> KeyCopy.unreachable(service)
    is ApiException.RateLimited -> RouteErrorCopy.RATE_LIMITED
    else -> RouteErrorCopy.UPSTREAM
}
