package httpapi

import (
	"strings"
	"unicode"
	"unicode/utf8"
)

const maxPCNameBytes = 64

// pcInfo is the optional "pc" object of GET /v1/me and the pair reply (docs/protocol.md §11.2).
type pcInfo struct {
	Name string `json:"name"`
}

// pcInfoOf is nil for an empty name, so "pc" is left out rather than sent with "name": "".
func pcInfoOf(name string) *pcInfo {
	if name == "" {
		return nil
	}
	return &pcInfo{Name: name}
}

// CleanPCName makes a host name safe to show on the phone: drops control (Cc) and format (Cf, which
// includes the bidi overrides and isolates), line/paragraph separators (Zl, Zp) and invalid UTF-8, trims spaces and caps the
// result at 64 bytes on a rune boundary. "" means no usable name.
func CleanPCName(name string) string {
	name = strings.Map(func(r rune) rune {
		if r == utf8.RuneError || unicode.In(r, unicode.Cc, unicode.Cf, unicode.Zl, unicode.Zp) {
			return -1
		}
		return r
	}, name)
	name = strings.TrimSpace(name)
	if len(name) > maxPCNameBytes {
		cut := maxPCNameBytes
		for cut > 0 && !utf8.RuneStart(name[cut]) {
			cut--
		}
		name = strings.TrimSpace(name[:cut])
	}
	return name
}
