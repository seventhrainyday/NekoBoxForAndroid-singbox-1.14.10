package io.nekohasekai.sagernet.ktx

// 配置 JSON 里明文敏感的字段名（shadowsocks/trojan/hysteria 等的 password、wireguard/reality 的
// private_key、hysteria 的 auth_str、mixed/socks 用户的 password、clash_api 的 secret、vless 的 uuid 等）。
// 这些内容只用于调试日志，打印前必须把值替换成 "***"。
private val SENSITIVE_KEYS = listOf(
    "password",
    "private_key",
    "pre_shared_key",
    "psk",
    "auth",
    "auth_str",
    "obfs_password",
    "token",
    "secret",
    "uuid",
)

private val SECRET_FIELD_REGEX = Regex(
    "(\"(?:" + SENSITIVE_KEYS.joinToString("|") + ")\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"",
    RegexOption.IGNORE_CASE
)

fun redactConfig(json: String): String = SECRET_FIELD_REGEX.replace(json) { match ->
    match.groupValues[1] + "\"***\""
}

// 链接里的 userinfo（密码）也要从日志里拿掉：tsubasa://***@host:port?...
fun redactLinkUserInfo(link: String): String {
    val schemeEnd = link.indexOf("://")
    if (schemeEnd < 0) return link
    val rest = link.substring(schemeEnd + 3)
    val at = rest.indexOf('@')
    if (at < 0) return link
    return link.substring(0, schemeEnd + 3) + "***@" + rest.substring(at + 1)
}
