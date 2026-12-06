# MP1f — MP1 review follow-ups (std, small)

Repo `/home/justcallmesu/project/personal/Aristotle`. Read `docs/multi-pc/runs/MP1/review-report.md` (APPROVE, 3 MINOR + 2 NIT),
`docs/multi-pc/runs/MP1/build-report.md`. MP1 is uncommitted in the tree; you finish it.

## Do
1. `server/internal/httpapi/pcname.go:29` `CleanPCName`: also drop line/paragraph separators (categories Zl, Zp), as `cleanName`
   does at `server/internal/httpapi/pair.go:117`. Other Zs (NBSP, U+3000) stay. Add table rows: interior U+2028, interior U+2029.
2. `server/internal/app/serve.go:139-142`: extract a small pure `pcNameOf(host string) string` (cut at the first dot, then
   `httpapi.CleanPCName`) and table-test it in the app package (`serve_test.go` or a new `pcname_test.go` there): FQDN,
   short, empty, dotted-only (".lan"), control chars.
3. `docs/protocol.md`: the `pc.name` text must not claim it equals the mDNS instance name. Say: the PC's host name up to the
   first dot, cleaned (control, format, line/paragraph separators removed, max 64 bytes); omitted when empty; may differ from
   the mDNS instance name, which is cut shorter and falls back to "PC". Update the character list.
Leave NIT combining-marks/private-use as is (reviewer agrees).

## Acceptance
RED first for 1 and 2 (run the new rows/test before the code change; report the failures). `cd server && gofmt -l . && go vet
./... && go test ./...` clean. Report `docs/multi-pc/runs/MP1/fix-report.md` (changes, RED evidence, test names).

## Files you may edit
`server/internal/httpapi/pcname.go`, `pcname_test.go`, `server/internal/app/serve.go` + a test file in `server/internal/app/`,
`docs/protocol.md`, `docs/multi-pc/runs/MP1/fix-report.md`. NOT yours: `android/**` (MP2f runs in parallel), everything else.

## Hard rules
Never git checkout/restore/stash/reset/commit/push. Shell: one simple command per call or a script with plain `bash`; no
`bash -c`, heredocs, chained `$(...)`. Kill only PIDs you started. No installs. Do not touch the running aristotle-server. Do not
edit skills, memory or agent config.
