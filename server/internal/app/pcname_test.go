package app

import "testing"

func TestPCNameOf(t *testing.T) {
	tests := []struct{ name, host, want string }{
		{"fqdn", "workstation.example.lan", "workstation"},
		{"short", "laptop", "laptop"},
		{"empty", "", ""},
		{"dotted only", ".lan", ""},
		{"control chars", "lap\x00top\n.lan", "laptop"},
		{"only control before dot", "\x07\x1b.lan", ""},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			if got := pcNameOf(tc.host); got != tc.want {
				t.Fatalf("pcNameOf(%q) = %q, want %q", tc.host, got, tc.want)
			}
		})
	}
}
