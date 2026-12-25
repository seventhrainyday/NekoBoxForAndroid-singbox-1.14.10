# 更新日志 / Changelog

本仓库是 [behindflower/NekoBoxForAndroid](https://github.com/behindflower/NekoBoxForAndroid) 的修改版：
libcore 换成官方 sing-box **v1.14.10**，并新增 **tsubasa** 协议支持。

## v1.5.9-mod-01

### 修复：路由「按应用」规则不命中（user_id 规则永远走 final）+ 内核升到 sing-box 1.14.11

**根因**：sing-box `route/process_cache.go` 的 `searchProcessInfo()` 先判 `isLocalSource(source)`；
TUN 进来的流量源地址是 TUN 客户端地址 `172.19.0.1`，而 libcore `platform_box.go` 的
`MyInterfaceAddress()` 返回 nil，`InterfaceFinder` 也认不出该地址 → 进程查找整段被跳过，
日志既没有 `found package name` 也没有 `failed to search process`，`user_id=[...]` 规则永不命中，全走 final。

**修复**
- `libcore/platform_java.go`：`BoxPlatformInterface` 新增 `MyInterfaceAddress() string`。
- `NativeInterface.kt`：实现 `myInterfaceAddress()` = `VpnService.PRIVATE_VLAN4_CLIENT + "," + VpnService.PRIVATE_VLAN6_CLIENT`
  （172.19.0.1 / fdfe:dcba:9876::1，从 Kotlin 侧常量传入，避免两处硬编码漂移）。
- `libcore/platform_box.go`：`MyInterfaceAddress()` 解析该字符串返回 `[]netip.Addr`；
  `FindConnectionOwner()` 增加 debug 日志（四元组、uid、包名、失败原因）；
  平台 `getConnectionOwnerUid()` 返回 -1 时（模拟器/容器里 netd sock_diag 不可用）回退 `/proc/net/{tcp,udp}[6]` 查 uid。
- 内核 **sing-box 1.14.10 → 1.14.11**（官方稳定版，仅 fixes and improvements）；完整 patch 重新应用到
  1.14.11（`buildScript/lib/core/patches/sing-box-v1.14.11-neko.patch`），`get_source_env.sh` / `upstream.conf` 同步更新；
  干净克隆 v1.14.11 → `git apply` → `go build` 通过。

## v1.5.8-mod-01

### 修复「检查更新」：查的是上游仓库 + 版本比较是 contains/!=，会把 1.5.7 提示降级到 1.4.2

- 仓库换成 `seventhrainyday/NekoBoxForAndroid-singbox-1.14.10`；「检查更新（正式版）」查 `releases/latest`；
  「预览版」改为查 `releases?per_page=30` 列表取最新的 prerelease（我们没有 preview tag，没有 prerelease 就提示已是最新）。
- 版本比较改为真比较（`utils/UpdateChecker.kt`）：从 tag（`v1.5.7-mod-01-singbox-1.14.10`）解析
  `x.y.z` 与 `-mod-NN`，按 (major, minor, patch, mod) 比较；只有远端**严格大于**当前版本才提示更新，
  相等 / 更旧 / tag 格式异常一律「已是最新」；不再用 `contains` / `!=`。
- 资产选择 `UpdateChecker.pickApkAsset`：按 `Build.SUPPORTED_ABIS` 顺序匹配 `-<abi>.apk` 后缀
  （`NekoBox-<版本>-arm64-v8a.apk` 等），不再乱回退到不匹配 ABI 的包。
- 单测 `UpdateCheckerTest` 6 例：远端更新 / 相等 / 更旧 / tag 格式异常 / 版本解析 / 资产按 ABI 选择。
- About 页的版本/GitHub 链接也指向本仓库。

## v1.5.7-mod-01

### 修复：tsubasa 链接解析把 userinfo 分隔冒号留在密码末尾（`passwordLen` 多 1，服务端静默丢包）

- 根因：`tsubasa://PASSWORD@host` 这类链接被旧版解析成 `"PASSWORD:"`（okhttp 对缺失的 password 返回
  空串，旧代码用 `pwd != null` 判断，空串也被拼上 `:`）。服务端 PSK 不匹配 → 静默丢包，
  握手只看到 `i/o timeout`。
- `TsubasaFmt.kt`：userinfo 按官方 `subscribe.ParseURI` 行为拆分（`username[:password]`），
  末尾冒号一律去掉；`PASSWORD`、`PASSWORD:`、`user:secret` 三种写法分别得到
  `PASSWORD`、`PASSWORD`、`user:secret`（与官方 Go 解析一致）。
- 老节点数据迁移：`tsubasaPasswordMigrated` 标记，已存节点密码以 `:` 结尾的自动去掉（一次性）。
- 调试日志脱敏：`ProxyInstance.buildConfig()` / `TestInstance` 打印配置前过 `redactConfig()`
  （`password` / `private_key` / `auth_str` / `uuid` / `secret` / `token` / `psk` 等字段值替换为 `***`）；
  `Try parse tsubasa link` 日志也改为 `redactLinkUserInfo()`（`tsubasa://***@host…`）。
- 单测：`TsubasaLinkTest` 增 3 个冒号相关用例（6 个全过）+ `ConfigRedactionTest`（2 个全过）。

## v1.5.6-mod-01

### tsubasa：Android 上握手建立失败 → 加诊断 + 修正默认值 + 端到端验证

**诊断（此前 Logger=nil，错误全被吞）**
- `relay.Config.Logger` 接到 sing-box logger（每行带 `tsubasa-relay:` 前缀）：握手重试、session 建立,
  streams 是否可用都进 App 日志；`waitReady` 超时/取消的错误会带上**最后一条握手失败原因**
  （如 `connection refused (retrying)` / `i/o timeout (retrying)`），URL 测试失败也有可读原因。
- startTunnel 打 `interface control: xxx (nil=…)`、`starting: server= transport= fec= fecGen= obfs= paths= mtu= passwordLen=`（密码只打长度）。
- `tsubasa: socket control (protect) OK …` / `… (protect) failed` 日志，确认 protect 是否生效。

**Android 握手路径**
- 握手从 `StartStateStart` 推迟到 `StartStatePostStart`（与 WireGuard endpoint 一致，TUN 入站先起）。
- controlFunc 在 `NewEndpoint` 时从 box ctx 解析并保存（Start 的 scope ctx 不稳）。
- `NativeInterface.autoDetectInterfaceControl` 记录 `vpnService==null` 和 `protect(fd)==false`；
  Go 侧 `sendFdToProtect`/`VpnService.protect` 失败也会打日志。

**默认值对齐官方文档**
- bean 默认 `fec=true`、`paths=4`（`fec_gen=16`、`fec_target=0.001` 不变）；旧数据库里的 tsubasa 节点做一次性迁移
  （`tsubasaDefaultsMigrated`，fec=false / paths=1 的自动改）。
- **FEC 两端不一致实测结论**：握手**仍然成功**、数据也照通（stream 正常），只是没有对端补包、等于没有纠错。
  即：「不一致 ≠ 连不上」，但按官方要求两端都开才能起到 FEC 的作用。

**验收环境说明**：redroid 容器原来内核没加载 tun 模块（`VpnJni: Cannot allocate TUN`），
需 `insmod tun.ko` + `mknod /dev/tun c 10 200`；redroid 的 adb 通道（docker 网桥私网地址）会被
VPN 全局路由劫持，验收时开了「绕过局域网」（bypassLan → VpnService 只路由公网段）。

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
