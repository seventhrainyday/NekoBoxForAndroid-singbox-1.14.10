# 更新日志 / Changelog

本仓库是 [behindflower/NekoBoxForAndroid](https://github.com/behindflower/NekoBoxForAndroid) 的修改版：
libcore 换成官方 sing-box **v1.14.10**，并新增 **tsubasa** 协议支持。

## v1.5.4-mod-01

### 修复：tsubasa / WireGuard 节点「显示连接成功但流量不走代理」

**根因**：`ConfigBuilder.kt` 只在「全局模式」里设置 `route.final`，规则模式和 forTest（URL 测试）配置从不设置。
tsubasa / WireGuard 是 **endpoint**，不在 `outbounds` 列表里；sing-box 在 `route.final` 为空时拿
**第一个 outbound**（`direct`）当默认出口 → 规则模式下所有流量、URL 测试（`boxapi.DialContext` 用
`Outbound().Default()`）全部走直连。握手成功是假成功。

**修复**
- `ConfigBuilder.kt`：`route.final_ = mainProxyTag` 无条件设置（规则模式 / 全局模式 / forTest 都设）。
  用户规则里 outbound=0(代理)/direct/block 的映射不变；direct/bypass 仍靠显式规则命中。
- `dns-remote` 加 `detour = mainProxyTag`：sing-box 的 DNS 传输默认用「空 direct 出站」直连拨号，
  不写 detour 远程 DNS 不会走隧道（注意：`route.final` 只影响路由，不影响 DNS 传输的拨号）。
- Go endpoint 数据面（`protocol/tsubasa`）：
  - 会话支持 streams 时，TCP 走 `relay.Client.OpenStream`、UDP 走 `OpenUDP`（`DatagramFlow`），
    否则走 gVisor netstack 的 PacketIO；**没有任何 direct 回退**，会话没建立就等待/报错。
  - tsubasa 自己的 socket（每条 path 的 UDP socket、tcp 流）通过 `relay.Config.Control` 接
    sing-box 的 `NetworkManager.ProtectFunc()/AutoDetectInterfaceFunc()`（Android 上是 VpnService.protect），
    避免 TUN 下握手包被自己抓回去成环。
  - `parseTsubasaLink` 补 `via` 参数；`toUri` 补 `ip` / `via`（对照 tsubasa 的 `subscribe.ParseURI`）。
- `buildScript/lib/core/patches/sing-box-v1.14.10-neko.patch` 现在是**完整** patch
  （含 tsubasa endpoint、xhttp/kcp、vless encryption、wireguard endpoint 等全部 Go 改动），
  在干净 v1.14.10 上 `git apply` 即可复现。

**验证**（本地 tsubasa 服务端 Streams+FEC+obfs；规则/全局/selector 三种配置）
- 不设 final（复现）→ 请求成功但隧道 dial 次数 0（走了直连）
- 设 final → 隧道 dial 次数 1；`outbound>>>tsx>>>traffic>>>uplink` 96 → 192 随流量增长
- UDP（SOCKS5 UDP ASSOCIATE）经隧道 echo 成功
- 负向：错密码 / 服务端没起 → 失败；隧道内目标不可达 → 首次读报 EOF
- Kotlin 单测：`tsubasa://` 链接解析 / 往返（ip、via、obfs、sni…）通过

## v1.5.3-mod-01
- 修 `decode config: endpoints[0].domain_strategy: unknown field`（TsubasaEndpointOptions 内嵌 DialerOptions）

## v1.5.2-mod-01
- 修 `decode config: endpoints[0]: unknown endpoint type: tsubasa`
  （libcore 的 endpoint 注册表里没注册 tsubasa，只注册了 wireguard）

## v1.5.1-mod-01
- 新增 tsubasa 协议支持（sing-box endpoint，`tsubasa://` 链接，设置界面）
- 数据库 v9 → v10（AutoMigration，新增 tsubasaBean 列）

## v1.5.0-mod-01
- sing-box 1.14.10 兼容修复（新 DNS server 格式、route action、TUN address 等）
- WireGuard → endpoint、XHTTP/KCP、VLESS encryption、TLS fragment → tls.fragment
- 自有签名、release 构建（R8 + 非 debuggable）
