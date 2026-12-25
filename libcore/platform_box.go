package libcore

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"libcore/procfs"
	"log"
	"net/netip"
	"strings"
	"syscall"

	"github.com/matsuridayo/libneko/neko_log"
	"github.com/sagernet/sing-box/adapter"
	sblog "github.com/sagernet/sing-box/log"
	"github.com/sagernet/sing-box/option"
	tun "github.com/sagernet/sing-tun"
	E "github.com/sagernet/sing/common/exceptions"
	"github.com/sagernet/sing/common/logger"
)

var boxPlatformInterfaceInstance adapter.PlatformInterface = &boxPlatformInterfaceWrapper{}

type boxPlatformInterfaceWrapper struct{}

func (w *boxPlatformInterfaceWrapper) ReadWIFIState(ctx context.Context) adapter.WIFIState {
	state := strings.Split(intfBox.WIFIState(), ",")
	return adapter.WIFIState{
		SSID:  state[0],
		BSSID: state[1],
	}
}

func (w *boxPlatformInterfaceWrapper) RequestPermissionForWIFIState() error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) Initialize(n adapter.NetworkManager) error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) UsePlatformAutoDetectInterfaceControl() bool {
	return true
}

func (w *boxPlatformInterfaceWrapper) AutoDetectInterfaceControl(fd int) error {
	// call protect_path
	if !isBgProcess {
		if err := sendFdToProtect(fd, "protect_path"); err != nil {
			log.Println("protect: sendFdToProtect(fd=", fd, ") failed:", err)
			return err
		}
		return nil
	}
	// bg process call VPNService
	if err := intfBox.AutoDetectInterfaceControl(int32(fd)); err != nil {
		log.Println("protect: VpnService.protect(fd=", fd, ") failed:", err)
		return err
	}
	return nil
}

func (w *boxPlatformInterfaceWrapper) UsePlatformInterface() bool {
	return true
}

func (w *boxPlatformInterfaceWrapper) OpenInterface(options *tun.Options, platformOptions option.TunPlatformOptions) (tun.Tun, error) {
	if len(options.IncludeUID) > 0 || len(options.ExcludeUID) > 0 {
		return nil, E.New("android: unsupported uid options")
	}
	if len(options.IncludeAndroidUser) > 0 {
		return nil, E.New("android: unsupported android_user option")
	}
	a, _ := json.Marshal(options)
	b, _ := json.Marshal(platformOptions)
	tunFd, err := intfBox.OpenTun(string(a), string(b))
	if err != nil {
		return nil, fmt.Errorf("intfBox.OpenTun: %v", err)
	}
	// Do you want to close it?
	tunFd, err = syscall.Dup(tunFd)
	if err != nil {
		return nil, fmt.Errorf("syscall.Dup: %v", err)
	}
	//
	options.FileDescriptor = int(tunFd)
	return tun.New(*options)
}

func (w *boxPlatformInterfaceWrapper) ProcessPlatformOptions(options option.TunPlatformOptions) error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) UsePlatformDefaultInterfaceMonitor() bool {
	return true
}

func (w *boxPlatformInterfaceWrapper) CreateDefaultInterfaceMonitor(l logger.Logger) tun.DefaultInterfaceMonitor {
	return &interfaceMonitorStub{}
}

func (w *boxPlatformInterfaceWrapper) UsePlatformNetworkInterfaces() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) NetworkInterfaces() ([]adapter.NetworkInterface, error) {
	return nil, errors.New("wtf")
}

func (w *boxPlatformInterfaceWrapper) UnderNetworkExtension() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) UnderAppStore() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) NetworkExtensionIncludeAllNetworks() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) ClearDNSCache() {
}

func (w *boxPlatformInterfaceWrapper) UsePlatformConnectionOwnerFinder() bool {
	return true
}

// debugLog 写一行到 App 日志（neko.log），前缀 [Debug] [libcore]。
func debugLog(format string, args ...any) {
	neko_log.LogWriter.Write([]byte("[Debug] [libcore] " + fmt.Sprintf(format, args...) + "\n"))
}

func (w *boxPlatformInterfaceWrapper) FindConnectionOwner(request *adapter.FindConnectionOwnerRequest) (*adapter.ConnectionOwner, error) {
	var uid int32
	proto := "?"
	var network string
	switch request.IpProtocol {
	case syscall.IPPROTO_TCP:
		proto = "tcp"
		network = "tcp"
	case syscall.IPPROTO_UDP:
		proto = "udp"
		network = "udp"
	default:
		debugLog("FindConnectionOwner proto=%d %s:%d -> %s:%d => failed: unknown protocol", request.IpProtocol, request.SourceAddress, request.SourcePort, request.DestinationAddress, request.DestinationPort)
		return nil, E.New("unknown network protocol: ", request.IpProtocol)
	}
	tuple := fmt.Sprintf("%s %s:%d -> %s:%d", proto, request.SourceAddress, request.SourcePort, request.DestinationAddress, request.DestinationPort)
	sourceAddr, serr := netip.ParseAddr(request.SourceAddress)
	destinationAddr, derr := netip.ParseAddr(request.DestinationAddress)
	var source, destination netip.AddrPort
	if serr == nil && derr == nil {
		source = netip.AddrPortFrom(sourceAddr, uint16(request.SourcePort))
		destination = netip.AddrPortFrom(destinationAddr, uint16(request.DestinationPort))
	}
	if useProcfs {
		if serr != nil {
			debugLog("FindConnectionOwner %s => failed: bad source addr: %v", tuple, serr)
			return nil, serr
		}
		if derr != nil {
			debugLog("FindConnectionOwner %s => failed: bad destination addr: %v", tuple, derr)
			return nil, derr
		}
		uid = procfs.ResolveSocketByProcSearch(network, source, destination)
		if uid == -1 {
			debugLog("FindConnectionOwner %s => failed: procfs: not found", tuple)
			return nil, E.New("procfs: not found")
		}
	} else {
		var err error
		uid, err = intfBox.FindConnectionOwner(request.IpProtocol, request.SourceAddress, request.SourcePort, request.DestinationAddress, request.DestinationPort)
		if err != nil {
			debugLog("FindConnectionOwner %s => failed: %v", tuple, err)
			return nil, err
		}
		if uid < 0 && serr == nil && derr == nil {
			// ConnectivityManager.getConnectionOwnerUid() 返回 -1（部分模拟器/容器里 netd 的 sock_diag 不可用），
			// 回退到 /proc/net/{tcp,udp}[6] 按本地地址:端口找 uid。
			fallbackUid := procfs.ResolveSocketByProcSearch(network, source, destination)
			if fallbackUid >= 0 {
				debugLog("FindConnectionOwner %s => platform uid=-1, procfs fallback uid=%d", tuple, fallbackUid)
				uid = fallbackUid
			}
		}
	}
	packageName, pkgErr := intfBox.PackageNameByUid(uid)
	if pkgErr != nil {
		debugLog("FindConnectionOwner %s => uid=%d package lookup failed: %v", tuple, uid, pkgErr)
	} else {
		debugLog("FindConnectionOwner %s => uid=%d package=%s", tuple, uid, packageName)
	}
	return &adapter.ConnectionOwner{
		UserId:              uid,
		AndroidPackageNames: []string{packageName},
	}, nil
}

func (w *boxPlatformInterfaceWrapper) UsePlatformWIFIMonitor() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) UsePlatformNotification() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) SendNotification(notification *adapter.Notification) error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) CancelNotification(identifier string, typeID int32) error {
	return nil
}

// MyInterfaceAddress 返回 TUN 的客户端地址（172.19.0.1 / fdfe:dcba:9876::1，由 Kotlin 侧从
// VpnService.PRIVATE_VLAN4_CLIENT / PRIVATE_VLAN6_CLIENT 传入，避免两处硬编码漂移）。
// sing-box 的 route.isLocalSource() 用它判断「源地址是不是本机 TUN 来的」，
// 否则 searchProcessInfo() 整段被跳过，按应用/uid 的路由规则永远不会命中。
func (w *boxPlatformInterfaceWrapper) MyInterfaceAddress() []netip.Addr {
	raw := intfBox.MyInterfaceAddress()
	var addrs []netip.Addr
	for _, item := range strings.Split(raw, ",") {
		item = strings.TrimSpace(item)
		if item == "" {
			continue
		}
		addr, err := netip.ParseAddr(item)
		if err != nil {
			debugLog("MyInterfaceAddress: bad address %q: %v", item, err)
			continue
		}
		addrs = append(addrs, addr)
	}
	return addrs
}

func (w *boxPlatformInterfaceWrapper) UsePlatformNeighborResolver() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) StartNeighborMonitor(listener adapter.NeighborUpdateListener) error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) CloseNeighborMonitor(listener adapter.NeighborUpdateListener) error {
	return nil
}

func (w *boxPlatformInterfaceWrapper) UsePlatformShell() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) CheckPlatformShell() error {
	return E.New("platform shell not supported")
}

func (w *boxPlatformInterfaceWrapper) OpenShellSession(user *adapter.PlatformUser, command string, env []string, term string, rows int32, cols int32) (adapter.ShellSession, error) {
	return nil, E.New("platform shell not supported")
}

func (w *boxPlatformInterfaceWrapper) LookupUser(username string) (*adapter.PlatformUser, error) {
	return nil, E.New("platform shell not supported")
}

func (w *boxPlatformInterfaceWrapper) LookupSFTPServer() (string, error) {
	return "", E.New("platform shell not supported")
}

func (w *boxPlatformInterfaceWrapper) ReadSystemSSHHostKey() ([]byte, error) {
	return nil, E.New("platform shell not supported")
}

func (w *boxPlatformInterfaceWrapper) TailscaleHostname() string {
	return ""
}

func (w *boxPlatformInterfaceWrapper) UsePlatformBridge() bool {
	return false
}

func (w *boxPlatformInterfaceWrapper) CreateBridge(options adapter.BridgeOptions) (adapter.BridgeSession, error) {
	return nil, E.New("platform bridge not supported")
}

// io.Writer

var disableSingBoxLog = false

func (w *boxPlatformInterfaceWrapper) Write(p []byte) (n int, err error) {
	// use neko_log
	if !disableSingBoxLog {
		log.Print(string(p))
	}
	return len(p), nil
}

// 日志

type boxPlatformLogWriterWrapper struct {
}

var boxPlatformLogWriter sblog.PlatformWriter = &boxPlatformLogWriterWrapper{}

func (w *boxPlatformLogWriterWrapper) DisableColors() bool { return true }

func (w *boxPlatformLogWriterWrapper) WriteMessage(level uint8, message string) {
	if !strings.HasSuffix(message, "\n") {
		message += "\n"
	}
	neko_log.LogWriter.Write([]byte(message))
}
