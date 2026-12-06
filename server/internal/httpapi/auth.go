package httpapi

import (
	"context"
	"net/http"
	"strings"

	"github.com/justcallmesu/aristotle/server/internal/devices"
	appversion "github.com/justcallmesu/aristotle/server/internal/version"
)

type deviceKey struct{}

// requireDevice lets the request through only with a valid
// "Authorization: Bearer <token>" for a non-revoked device.
func requireDevice(store *devices.Store, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		dev, ok := store.Authenticate(bearerToken(r))
		if !ok {
			w.Header().Set("WWW-Authenticate", "Bearer")
			writeError(w, http.StatusUnauthorized, "unauthorized")
			return
		}
		next.ServeHTTP(w, r.WithContext(context.WithValue(r.Context(), deviceKey{}, dev)))
	})
}

// bearerToken returns the token of a Bearer Authorization header, or "".
func bearerToken(r *http.Request) string {
	scheme, token, ok := strings.Cut(r.Header.Get("Authorization"), " ")
	if !ok || !strings.EqualFold(scheme, "Bearer") {
		return ""
	}
	return strings.TrimSpace(token)
}

// DeviceFrom returns the authenticated device of a request.
func DeviceFrom(ctx context.Context) (devices.Public, bool) {
	d, ok := ctx.Value(deviceKey{}).(devices.Public)
	return d, ok
}

type meResponse struct {
	DeviceID string        `json:"device_id"`
	Name     string        `json:"name"`
	Terminal terminalFlags `json:"terminal"`
	Server   serverInfo    `json:"server"`
	PC       *pcInfo       `json:"pc,omitempty"`
}

// serverInfo lets the phone check compatibility (docs/protocol.md §0, §11.2).
type serverInfo struct {
	Version          string `json:"version"`
	Protocol         int    `json:"protocol"`
	MinPhoneProtocol int    `json:"min_phone_protocol"`
}

// terminalFlags tell the phone whether to show the terminal: both must be true (docs/protocol.md §14).
type terminalFlags struct {
	Enabled bool `json:"enabled"`
	Granted bool `json:"granted"`
}

func meHandler(version, pcName string, t TerminalServer) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		dev, _ := DeviceFrom(r.Context())
		res := meResponse{DeviceID: dev.ID, Name: dev.Name, Server: serverInfo{Version: version, Protocol: appversion.ProtocolVersion, MinPhoneProtocol: appversion.MinPhoneProtocol}, PC: pcInfoOf(pcName)}
		if t != nil {
			res.Terminal.Enabled, res.Terminal.Granted = t.Status(dev.ID)
		}
		writeJSON(w, http.StatusOK, res)
	})
}
