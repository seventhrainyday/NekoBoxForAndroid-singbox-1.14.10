package io.nekohasekai.sagernet.utils

/**
 * 更新检查用的纯逻辑（不依赖 Android），方便单测。
 *
 * 我们的 tag 形如：v1.5.7-mod-01-singbox-1.14.10
 * 当前版本（BuildConfig.VERSION_NAME）形如：1.5.7-mod-01
 */
object UpdateChecker {

    const val REPO = "seventhrainyday/NekoBoxForAndroid-singbox-1.14.10"

    // 只认开头的 vX.Y.Z(-mod-N)?；后面跟什么（-singbox-1.14.10 等）不影响。
    private val VERSION_REGEX = Regex("""^[vV]?(\d+)\.(\d+)\.(\d+)(?:-mod-(\d+))?""")

    data class Version(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val mod: Int,
    ) : Comparable<Version> {
        override fun compareTo(other: Version): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)
            return mod.compareTo(other.mod)
        }
    }

    /** 解析版本/tag；格式异常返回 null。 */
    fun parseVersion(text: String?): Version? {
        if (text.isNullOrBlank()) return null
        val m = VERSION_REGEX.find(text.trim()) ?: return null
        if (m.range.first != 0) return null
        val major = m.groupValues[1].toIntOrNull() ?: return null
        val minor = m.groupValues[2].toIntOrNull() ?: return null
        val patch = m.groupValues[3].toIntOrNull() ?: return null
        val mod = m.groupValues[4].ifEmpty { "0" }.toIntOrNull() ?: return null
        return Version(major, minor, patch, mod)
    }

    /**
     * 远端 tag 严格大于当前版本才提示更新。
     * 相等 / 更旧 / 任一格式异常 → false（提示已是最新）。
     */
    fun isNewer(remoteTag: String?, currentVersion: String?): Boolean {
        val remote = parseVersion(remoteTag) ?: return false
        val current = parseVersion(currentVersion) ?: return false
        return remote > current
    }

    /**
     * 从资产文件名里挑出设备 ABI 对应的 APK：NekoBox-<版本>-<abi>.apk。
     * 只接受以 "-<abi>.apk" 结尾的精确匹配，或名字里不带任何 ABI 的通用包；
     * 找不到返回 null（由调用方提示没有对应 ABI 的包）。
     */
    fun pickApkAsset(names: List<String>, supportedAbis: List<String>): String? {
        val apks = names.filter { it.lowercase().endsWith(".apk") }
        if (apks.isEmpty()) return null
        for (abi in supportedAbis) {
            if (abi.isBlank()) continue
            val needle = "-${abi.lowercase()}.apk"
            apks.firstOrNull { it.lowercase().endsWith(needle) }?.let { return it }
        }
        return apks.firstOrNull { name ->
            val n = name.lowercase()
            !n.contains("arm64") && !n.contains("armeabi") &&
                !n.contains("x86_64") && !n.contains("x86")
        }
    }
}
