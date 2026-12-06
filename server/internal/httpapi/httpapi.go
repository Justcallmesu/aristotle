// Package httpapi holds the HTTP routers and handlers.
package httpapi

import (
	"context"
	"encoding/json"
	"log/slog"
	"net/http"

	"github.com/justcallmesu/aristotle/server/internal/devices"
	"github.com/justcallmesu/aristotle/server/internal/pairing"
	"github.com/justcallmesu/aristotle/server/internal/pcstatus"
	appversion "github.com/justcallmesu/aristotle/server/internal/version"
)

type healthResponse struct {
	Status   string `json:"status"`
	Version  string `json:"version"`
	Protocol int    `json:"protocol"`
}

type errorResponse struct {
	Error string `json:"error"`
}

// Deps are what the phone-facing routes need.
type Deps struct {
	Codes   *pairing.Codes
	Devices *devices.Store
	// Rejects limits the "pairing attempts rejected" log line; share one across listeners.
	Rejects *RejectLog
	// Relay serves GET /v1/ws; nil leaves the route out (404 with a valid token).
	Relay RelayServer
	// Terminal serves GET /v1/terminal and the /v1/me terminal flags; nil leaves the route out and
	// reports the terminal disabled.
	Terminal TerminalServer
	// Listener is the listener kind ("lan", "tailscale") for the relay's audit line.
	Listener string
	// Addresses lists the listeners bound right now, for the pair response and GET /v1/addresses;
	// nil means none.
	Addresses func() []Address
	// PCStatus serves GET /v1/pc-status (docs/protocol.md §16); nil leaves the route out.
	PCStatus func(context.Context) pcstatus.Status
	// Stocks serves /v1/stocks/* (docs/protocol.md §20) behind the device token; nil leaves the routes out.
	Stocks http.Handler
	// AppDir holds aristotle.apk + aristotle.json for GET /v1/app/update and /v1/app/apk
	// (docs/protocol.md §21); empty leaves the routes out.
	AppDir string
	// PCName is the short, already cleaned host name for the "pc" object of /v1/me and the pair
	// reply (CleanPCName); empty leaves "pc" out.
	PCName string
}

// Address is one listener URL the phone can use (docs/protocol.md §11.2). Every URL is https://.
type Address struct {
	URL   string `json:"url"`
	Kind  string `json:"kind"` // "lan" or "tailscale"
	Iface string `json:"iface"`
}

type addressesResponse struct {
	Addresses []Address `json:"addresses"`
}

// addresses never returns nil, so the JSON is always an array.
func (d Deps) addresses() []Address {
	if d.Addresses == nil {
		return []Address{}
	}
	if list := d.Addresses(); list != nil {
		return list
	}
	return []Address{}
}

// RelayServer upgrades an authenticated /v1/ws request and relays it to Hermes (package relay).
type RelayServer interface {
	ServeRelay(w http.ResponseWriter, r *http.Request, deviceID, listener string)
}

// TerminalServer is the remote terminal (package terminal, docs/protocol.md §14).
type TerminalServer interface {
	// Status reports the terminal switch and whether the device holds a grant.
	Status(deviceID string) (enabled, granted bool)
	// ServeTerminal upgrades an authenticated, admitted /v1/terminal request and runs the shell.
	ServeTerminal(w http.ResponseWriter, r *http.Request, deviceID, listener string)
}

// NewRouter returns the loopback handler: health only.
func NewRouter(version string, log *slog.Logger) http.Handler {
	return logRequests(log, newMux(version))
}

// NewRemoteRouter returns the handler for the LAN and Tailscale listeners.
// Every /v1/* route needs a device token except POST /v1/pair.
func NewRemoteRouter(version string, log *slog.Logger, d Deps) http.Handler {
	mux := newMux(version)
	if d.Rejects == nil {
		d.Rejects = NewRejectLog(log)
	}
	mux.Handle("POST /v1/pair", pairHandler(d, log, d.Rejects))
	mux.Handle("GET /v1/me", requireDevice(d.Devices, meHandler(version, d.PCName, d.Terminal)))
	mux.Handle("GET /v1/addresses", requireDevice(d.Devices, addressesHandler(d)))
	if d.PCStatus != nil {
		mux.Handle("GET /v1/pc-status", requireDevice(d.Devices, pcStatusHandler(d.PCStatus)))
	}
	if d.AppDir != "" {
		mux.Handle("GET /v1/app/update", requireDevice(d.Devices, appUpdateHandler(d.AppDir, log)))
		mux.Handle("GET /v1/app/apk", requireDevice(d.Devices, appAPKHandler(d.AppDir, log)))
	}
	if d.Stocks != nil {
		mux.Handle("/v1/stocks/", requireDevice(d.Devices, d.Stocks))
	}
	if d.Relay != nil {
		mux.Handle("GET /v1/ws", requireDevice(d.Devices, relayHandler(d.Relay, d.Listener)))
	}
	if d.Terminal != nil {
		mux.Handle("GET /v1/terminal", requireDevice(d.Devices, terminalHandler(d.Terminal, d.Listener)))
	}
	mux.Handle("/v1/", requireDevice(d.Devices, http.NotFoundHandler()))
	return logRequests(log, mux)
}

func newMux(version string) *http.ServeMux {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /healthz", healthHandler(version))
	return mux
}

func healthHandler(version string) http.HandlerFunc {
	return func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, healthResponse{Status: "ok", Version: version, Protocol: appversion.ProtocolVersion})
	}
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(v)
}

func writeError(w http.ResponseWriter, status int, msg string) {
	writeJSON(w, status, errorResponse{Error: msg})
}

// addressesHandler lists the current listeners, so a paired phone learns new addresses (DHCP, Tailscale
// turned on) without pairing again.
func addressesHandler(d Deps) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		writeJSON(w, http.StatusOK, addressesResponse{Addresses: d.addresses()})
	})
}

// pcStatusHandler is read-only: it reads /sys and /proc, never Hermes' files.
func pcStatusHandler(status func(context.Context) pcstatus.Status) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		writeJSON(w, http.StatusOK, status(r.Context()))
	})
}

func relayHandler(relay RelayServer, listener string) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		dev, _ := DeviceFrom(r.Context())
		relay.ServeRelay(w, r, dev.ID, listener)
	})
}

// terminalHandler refuses a device that may not open a terminal with 403 and a JSON reason, after the
// token check (401) and before any upgrade; the terminal re-checks after it registers the socket.
func terminalHandler(t TerminalServer, listener string) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		dev, _ := DeviceFrom(r.Context())
		switch enabled, granted := t.Status(dev.ID); {
		case !enabled:
			writeError(w, http.StatusForbidden, "terminal_disabled")
		case !granted:
			writeError(w, http.StatusForbidden, "terminal_not_granted")
		default:
			t.ServeTerminal(w, r, dev.ID, listener)
		}
	})
}
