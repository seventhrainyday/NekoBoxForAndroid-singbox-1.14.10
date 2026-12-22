package io.nekohasekai.sagernet.fmt.wireguard

import moe.matsuri.nb4a.SingBoxOptions
import moe.matsuri.nb4a.utils.Util
import moe.matsuri.nb4a.utils.listByLineOrComma

fun genReserved(anyStr: String): String {
    try {
        val list = anyStr.listByLineOrComma()
        val ba = ByteArray(3)
        if (list.size == 3) {
            list.forEachIndexed { index, s ->
                val i = s
                    .replace("[", "")
                    .replace("]", "")
                    .replace(" ", "")
                    .toIntOrNull() ?: return anyStr
                ba[index] = i.toByte()
            }
            return Util.b64EncodeOneLine(ba)
        } else {
            return anyStr
        }
    } catch (e: Exception) {
        return anyStr
    }
}

fun buildSingBoxOutboundWireguardBean(bean: WireGuardBean): SingBoxOptions.Outbound_WireGuardOptions {
    return SingBoxOptions.Outbound_WireGuardOptions().apply {
        type = "wireguard"
        server = bean.serverAddress
        server_port = bean.serverPort
        local_address = bean.localAddress.listByLineOrComma()
        private_key = bean.privateKey
        peer_public_key = bean.peerPublicKey
        pre_shared_key = bean.peerPreSharedKey
        mtu = bean.mtu
        if (bean.reserved.isNotBlank()) reserved = genReserved(bean.reserved)
    }
}

fun genReservedInts(anyStr: String): List<Int>? {
    val list = anyStr.listByLineOrComma()
    if (list.size == 3) {
        val ints = list.mapNotNull {
            it.replace("[", "").replace("]", "").replace(" ", "").toIntOrNull()
        }
        if (ints.size == 3) return ints
    }
    return try {
        val ba = android.util.Base64.decode(anyStr.trim(), android.util.Base64.DEFAULT)
        if (ba.size == 3) ba.map { it.toInt() and 0xFF } else null
    } catch (_: Exception) {
        null
    }
}

// sing-box 1.11+：wireguard outbound 已移除，改为 endpoint
fun buildSingBoxEndpointWireguardBean(bean: WireGuardBean): SingBoxOptions.WireGuardEndpointOptions {
    return SingBoxOptions.WireGuardEndpointOptions().apply {
        type = "wireguard"
        mtu = bean.mtu
        address = bean.localAddress.listByLineOrComma()
        private_key = bean.privateKey
        peers = listOf(SingBoxOptions.WireGuardEndpointPeer().apply {
            address = bean.serverAddress
            port = bean.serverPort
            public_key = bean.peerPublicKey
            if (bean.peerPreSharedKey.isNotBlank()) pre_shared_key = bean.peerPreSharedKey
            allowed_ips = listOf("0.0.0.0/0", "::/0")
            if (bean.reserved.isNotBlank()) {
                genReservedInts(bean.reserved)?.let { reserved = it }
            }
        })
    }
}
