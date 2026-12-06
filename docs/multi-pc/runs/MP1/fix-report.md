# MP1f fix report

## Changes
1. `server/internal/httpapi/pcname.go`: `CleanPCName` also drops Zl/Zp (U+2028, U+2029); doc comment updated. Other Zs (NBSP, U+3000) stay.
2. `server/internal/app/serve.go`: new pure `pcNameOf(host)` (cut at first dot, then `httpapi.CleanPCName`); `newServer` uses it.
3. `docs/protocol.md` (`pc` paragraph): no longer claims the name equals the mDNS instance name. It now says: host name up to the first dot, cleaned (Cc, Cf, Zl, Zp, invalid UTF-8 removed, max 64 bytes); omitted when empty; may differ from the mDNS instance name, which is cut shorter and falls back to "PC".
4. NIT (combining marks, private use): left as is.

## Tests
- `httpapi/pcname_test.go`, `TestCleanPCName` new rows: `interior line separator`, `interior paragraph separator`, `nbsp kept`, `ideographic space kept`.
- `app/pcname_test.go` (new), `TestPCNameOf`: `fqdn`, `short`, `empty`, `dotted only`, `control chars`, `only control before dot`.

## RED (before the code change)
- `go test ./internal/httpapi -run TestCleanPCName`: FAIL `interior_line_separator` (got `"ab\u2028cd"`, want `"abcd"`) and `interior_paragraph_separator` (same with `\u2029`). The two Zs rows passed.
- `go test ./internal/app -run TestPCNameOf`: build failed, `undefined: pcNameOf`.

## GREEN
`cd server && gofmt -l . && go vet ./... && go test ./...`: gofmt prints nothing, vet clean, all packages `ok`.
