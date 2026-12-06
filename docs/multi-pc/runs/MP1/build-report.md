# MP1 build report

## Files changed
- `server/internal/httpapi/pcname.go` (new): `pcInfo`, `pcInfoOf`, `CleanPCName`.
- `server/internal/httpapi/pcname_test.go` (new): tests.
- `server/internal/httpapi/auth.go`: `meResponse.PC *pcInfo` (`pc,omitempty`); `meHandler(version, pcName, t)`.
- `server/internal/httpapi/pair.go`: `pairResponse.PC`, filled from `d.PCName`.
- `server/internal/httpapi/httpapi.go`: `Deps.PCName`; passed to `meHandler`.
- `server/internal/app/serve.go`: `server.pcName`, computed once in `newServer` (`os.Hostname()`, cut at the first dot, `CleanPCName`), passed in `Deps`.
- `docs/protocol.md` (§11.2 pair and `/v1/me` rows, new `pc` paragraph with the additive note), `CHANGELOG.md` (Unreleased "Server:" bullet).

No protocol version change. The QR payload is untouched.

## Old-phone decoders (both ignore unknown keys)
- `/v1/me`: `ServerClient.kt:188` decodes `MeBody` (`:68`) through `decode` (`:205-206`) with `HermesJson`, which sets `ignoreUnknownKeys = true` (`RpcFrames.kt:18-19`).
- Pair 201: `ServerClient.kt:196` decodes `PairBody` (`:58-62`) through the same `decode` and `HermesJson`.

## Tests added (`httpapi/pcname_test.go`)
- `TestCleanPCName`: plain, spaces trimmed, control chars, bidi override and isolates, zero-width joiner, unicode kept, all-control gives empty, empty, exactly 64, ASCII over the cap, multibyte cut on a rune boundary (30x"日" gives 21), rune straddling the cap dropped, trailing space after the cut trimmed.
- `TestMeIncludesPCName`, `TestMeOmitsPCWhenNameEmpty`, `TestPairReplyIncludesPCName`, `TestPairReplyOmitsPCWhenNameEmpty`.

## RED evidence
Tests were written first and run on the unchanged code. `go test ./internal/httpapi/` failed to build:
`undefined: CleanPCName`, `unknown field PCName in struct literal of type Deps`, `p.PC undefined (type pairResponse has no field or method PC)`.
So the RED is a compile failure, not individual assertion failures.

## Gate
- `go vet ./...` clean, `go test ./...` all ok, `gofmt -l` empty.
- `GATE_ONLY=server bash docs/v1-tickets/gates.sh docs/multi-pc/runs/MP1`: PASS server-gofmt, server-vet, server-test (924 passed, 0 failed); android and scripts SKIP.

## Assumed
- The cut at the first dot is repeated in `serve.go` rather than calling `discovery.ShortHost`, because that function returns "PC" for an empty host and the brief wants `pc` omitted when empty.
- The sanitiser drops only Cc and Cf and invalid UTF-8, as the brief says. It is not the same as the stricter `cleanName` for device names, which also drops Zl and Zp.
- The app-layer wiring (`pcName` in `newServer`) has no test of its own. It is covered only by the httpapi tests plus `go vet`.
