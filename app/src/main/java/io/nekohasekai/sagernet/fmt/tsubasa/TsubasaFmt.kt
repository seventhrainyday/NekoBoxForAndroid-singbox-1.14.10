package io.nekohasekai.sagernet.fmt.tsubasa

import io.nekohasekai.sagernet.fmt.AbstractBean
import io.nekohasekai.sagernet.ktx.wrapIPV6Host
import moe.matsuri.nb4a.SingBoxOptions
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLEncoder

// tsubasa://PASSWORD@host:port?transport=tcp&obfs=tls&sni=x&look=quic&ip=10.9.0.5/24#Name
fun parseTsubasaLink(url: String): TsubasaBean {
    val link = url.trim().replaceFirst("tsubasa://", "https://").toHttpUrlOrNull()
        ?: error("invalid tsubasa link $url")
    val bean = TsubasaBean()
    bean.serverAddress = link.host
    bean.serverPort = link.port
    bean.name = link.fragment ?: ""
    val user = link.username
    val pwd = link.password
    // 对照官方 subscribe.ParseURI：username[:password]，两段都有则保留冒号连接；
    // okhttp 对 password 缺失返回 ""，不带冒号形式与带冒号形式必须解析出同一个密码。
    // 末尾冒号（空 password 段 / 旧版本遗留）一律去掉。
    bean.password = (if (pwd.isNullOrEmpty()) user else "$user:$pwd").trimEnd(':')
    link.queryParameter("transport")?.also { bean.transport = it.lowercase() }
    link.queryParameter("obfs")?.also {
        bean.obfsPrefix = it.lowercase()
        bean.obfs = bean.obfsPrefix != "none" && bean.obfsPrefix != ""
    }
    link.queryParameter("sni")?.also { bean.sni = it }
    link.queryParameter("look")?.also { bean.look = it.lowercase() }
    link.queryParameter("ip")?.also { bean.address = it }
    link.queryParameter("via")?.also { bean.via = it }
    bean.initializeDefaultValues()
    return bean
}

fun TsubasaBean.toUri(): String {
    val sb = StringBuilder("tsubasa://")
    if (password.isNotBlank()) sb.append(password).append("@")
    sb.append(serverAddress.wrapIPV6Host()).append(":").append(serverPort)
    val params = ArrayList<String>()
    if (transport.isNotBlank() && transport != "udp") params.add("transport=$transport")
    if (obfs == true && obfsPrefix.isNotBlank() && obfsPrefix != "none") params.add("obfs=$obfsPrefix")
    if (sni.isNotBlank()) params.add("sni=$sni")
    if (look.isNotBlank()) params.add("look=$look")
    if (address.isNotBlank()) params.add("ip=" + URLEncoder.encode(address, "UTF-8"))
    if (!via.isNullOrBlank()) params.add("via=" + URLEncoder.encode(via, "UTF-8"))
    if (params.isNotEmpty()) sb.append("?").append(params.joinToString("&"))
    if (name.isNotBlank()) sb.append("#").append(name)
    return sb.toString()
}

fun buildSingBoxEndpointTsubasa(bean: TsubasaBean): SingBoxOptions.TsubasaEndpointOptions {
    return SingBoxOptions.TsubasaEndpointOptions().apply {
        type = "tsubasa"
        server = bean.serverAddress.wrapIPV6Host() + ":" + bean.serverPort
        password = bean.password
        address = bean.address
        dns = bean.dns
        mtu = bean.mtu
        if (bean.transport.isNotBlank()) transport = bean.transport
        if (bean.sni.isNotBlank()) sni = bean.sni
        if (bean.insecure == true) insecure = true
        if (bean.obfs == true) {
            obfs = true
            if (!bean.obfsPrefix.isNullOrBlank()) obfs_prefix = bean.obfsPrefix
        }
        if (!bean.look.isNullOrBlank()) look = bean.look
        if (!bean.lookName.isNullOrBlank()) look_name = bean.lookName
        if (bean.paths != null && bean.paths != 1) paths = bean.paths
        if (bean.fec == true) fec = true
        if (bean.fecGen != null) fec_gen = bean.fecGen
        if (bean.fecMin != null && bean.fecMin != 0) fec_min = bean.fecMin
        bean.fecTarget?.toDoubleOrNull()?.let { fec_target = it }
        if (!bean.policy.isNullOrBlank()) policy = bean.policy
        if (!bean.window.isNullOrBlank()) window = bean.window
        if (bean.keepalive != null) keepalive = bean.keepalive
    }
}
