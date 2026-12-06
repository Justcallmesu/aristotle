package httpapi

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"strings"
	"testing"
	"unicode/utf8"
)

func TestCleanPCName(t *testing.T) {
	tests := []struct{ name, in, want string }{
		{"plain", "laptop", "laptop"},
		{"already cut fqdn", "workstation", "workstation"},
		{"spaces trimmed", "  my pc  ", "my pc"},
		{"control chars", "lap\x00top\n\x07", "laptop"},
		{"bidi override", "ab\u202Ecd\u2066ef\u2069", "abcdef"},
		{"zero width joiner", "a\u200Db", "ab"},
		{"interior line separator", "ab\u2028cd", "abcd"},
		{"interior paragraph separator", "ab\u2029cd", "abcd"},
		{"nbsp kept", "ab\u00A0cd", "ab\u00A0cd"},
		{"ideographic space kept", "ab\u3000cd", "ab\u3000cd"},
		{"unicode kept", "Büro-PC", "Büro-PC"},
		{"all control", "\x00\x1b\u202E\u2066 \t", ""},
		{"empty", "", ""},
		{"exactly 64 bytes", strings.Repeat("a", 64), strings.Repeat("a", 64)},
		{"ascii over cap", strings.Repeat("a", 100), strings.Repeat("a", 64)},
		// 3-byte runes: 21 fit in 63 bytes, a 22nd would reach 66.
		{"multibyte cut on rune boundary", strings.Repeat("日", 30), strings.Repeat("日", 21)},
		// 63 ASCII bytes then a 2-byte rune would reach 65: dropped whole.
		{"rune straddling the cap dropped", strings.Repeat("a", 63) + "é", strings.Repeat("a", 63)},
		{"trailing space after cut trimmed", strings.Repeat("a", 63) + " b", strings.Repeat("a", 63)},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			got := CleanPCName(tc.in)
			if got != tc.want {
				t.Fatalf("CleanPCName(%q) = %q, want %q", tc.in, got, tc.want)
			}
			if len(got) > 64 || !utf8.ValidString(got) {
				t.Fatalf("result %q: %d bytes, valid=%v", got, len(got), utf8.ValidString(got))
			}
		})
	}
}

func remoteWithPC(t *testing.T, name string) *remote {
	t.Helper()
	rm := newRemote(t)
	rm.h = NewRemoteRouter("t", slog.New(slog.NewTextHandler(rm.logs, nil)),
		Deps{Codes: rm.codes, Devices: rm.store, PCName: name})
	return rm
}

func TestMeIncludesPCName(t *testing.T) {
	rm := remoteWithPC(t, "workstation")
	p := rm.pair(t, "", "Poco X5")
	var raw map[string]any
	if err := json.Unmarshal(rm.do(http.MethodGet, "/v1/me", "", p.Token).Body.Bytes(), &raw); err != nil {
		t.Fatal(err)
	}
	pc, _ := raw["pc"].(map[string]any)
	if len(pc) != 1 || pc["name"] != "workstation" {
		t.Fatalf("pc = %v", raw["pc"])
	}
}

func TestMeOmitsPCWhenNameEmpty(t *testing.T) {
	rm := remoteWithPC(t, "")
	p := rm.pair(t, "", "Poco X5")
	body := rm.do(http.MethodGet, "/v1/me", "", p.Token).Body.String()
	if strings.Contains(body, `"pc"`) || strings.Contains(body, `"name":""`) {
		t.Fatalf("me body has pc: %s", body)
	}
}

func TestPairReplyIncludesPCName(t *testing.T) {
	rm := remoteWithPC(t, "workstation")
	p := rm.pair(t, "", "")
	if p.PC == nil || p.PC.Name != "workstation" {
		t.Fatalf("pair pc = %+v", p.PC)
	}
}

func TestPairReplyOmitsPCWhenNameEmpty(t *testing.T) {
	rm := remoteWithPC(t, "")
	iss, err := rm.codes.Start("")
	if err != nil {
		t.Fatal(err)
	}
	body, _ := json.Marshal(pairRequest{Code: iss.Code})
	rec := rm.do(http.MethodPost, "/v1/pair", string(body), "")
	if rec.Code != http.StatusCreated || strings.Contains(rec.Body.String(), `"pc"`) {
		t.Fatalf("pair = %d %s", rec.Code, rec.Body.String())
	}
}
