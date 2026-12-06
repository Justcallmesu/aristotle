# MP1 review report

**Verdict: APPROVE** (no blockers or majors; 3 MINOR, 2 NIT recommended)

Scope: `git diff -- server docs/protocol.md CHANGELOG.md`, plus `pcname.go` and `pcname_test.go`. Experiment: a copy of `CleanPCName` run on edge inputs, in `/home/justcallmesu/.hermes/profiles/pm/cache/scratch/mp1-review/`. Nothing else was touched.

## 1. Old phones: confirmed
- `git show HEAD:…/ServerClient.kt`: `MeBody` (`terminal`, `server`) and `PairBody` (`device_id`, `token`, `addresses`) are `@Serializable` with no strict option. Both decode through `decode()`, which calls `HermesJson.decodeFromString`.
- `git show HEAD:…/RpcFrames.kt`: `HermesJson` sets `ignoreUnknownKeys = true`, so an extra `pc` object is ignored.
- `git diff HEAD v2.3.0` on both files is empty, so the v2.3.0 tag has identical code.
- No other client of `/v1/me` or `/v1/pair`: grep of `desktop/`, `scripts/` and `install.sh` for `v1/me`, `v1/pair` and `deny_unknown_fields` finds nothing. The remaining hits are server code and Android code (the `android/` working tree was not checked for the in-progress MP2 change).

## 2. Sanitiser
Experiment results for `CleanPCName`:

| Input | Result |
|---|---|
| Invalid UTF-8 (a lone-surrogate encoding `\xED\xA0\x80`), U+FFFD | removed |
| NUL, U+0085 | removed (Cc) |
| Tag characters U+E0041 | removed (Cf) |
| Only spaces, only U+2028, only U+2029 | empty, so `pc` is omitted |
| NBSP or U+2028/2029 at the ends | trimmed (TrimSpace) |
| 100 bytes | cut to 64 bytes on a character boundary (tested) |
| **`a\u2028b`, `a\u2029b`** | **kept, interior** |
| `a\u3000b`, `a\u00A0b` | kept, interior |
| `\u0301` (combining mark only) | kept, a 2-byte "name" |
| U+E000 (private use) | kept |

- **MINOR** `pcname.go:29`: interior Zl/Zp (U+2028/2029) survive. A hostname containing a line separator would reach the phone as a line break in a title. JSON escapes it safely in transit, so this is a display issue only.
  - Decision: drop Zl and Zp. `cleanName` (`pair.go:117`) already does, and it is a one-line change: `unicode.In(r, unicode.Cc, unicode.Cf, unicode.Zl, unicode.Zp)`.
  - Zs-other (NBSP, U+3000, and so on): leave them. They are only spaces, and the ends are already trimmed. Optionally map them to U+0020.
  - Add a test case for `a\u2028b`.
- **NIT** `pcname.go:29`: a name made only of combining marks, or of private-use characters, passes. It is not realistic for a hostname, so I would not add anything.

## 3. Wiring
- **MINOR** `serve.go:141`: the name is **not** identical to the mDNS one in all cases. `InstanceName` (`discovery.go:80-88`) uses the raw `ShortHost(host)` cut to about 36 runes, because `maxLabel - len("Aristotle on ") - len(hint suffix)` is roughly 36 runes. `pc.name` is cleaned and capped at 64 bytes.
  - The two differ for hostnames longer than about 36 bytes.
  - They differ for hostnames with control or format characters, because mDNS does not clean them.
  - They differ for an empty host, or one that starts with a dot. mDNS says `"PC"`; `pc` is omitted.
  - They agree for ordinary short hostnames, which are the realistic case.
  - MP5 must not compare `pc.name` with the mDNS instance string literally. It should compare the full short host, or be told the cut differs.
  - Fix, if exactness is wanted: use `discovery.ShortHost(host)` in `serve.go`, and treat the `"PC"` fallback as "no name" by checking `host` for a leading cut of "" before calling it. This removes the duplicated first-dot cut. Alternatively, document the difference in `protocol.md`.
  - Note: `protocol.md` says "the host name the mDNS announcement uses (§15)". That is inaccurate for the cases above. Reword it, e.g. "the short host name (cut at the first dot) that the mDNS announcement also uses".
- **MINOR** `serve.go:139-142`: the wiring has no test, and one is cheap. `serve_test.go:109` already builds a `newServer`.
  - Cheap option: move the logic into a tiny `pcNameOf(host string) string` and table-test it, including `""`, `".x"` and `"a.b"`.
  - Alternative: assert `srv.pcName == httpapi.CleanPCName(firstDotCut(os.Hostname()))` after `newServer`, though that is partly tautological.
  - The helper plus a table test would also pin M12-style regressions at the app layer, such as `""` leaking into `Deps`.
- `os.Hostname()` errors are ignored. That is fine, since an empty name means `pc` is omitted.

## 4. Docs
- `protocol.md` rows for `/v1/pair` and `/v1/me` are correct. The `pc` paragraph matches the code: Cc/Cf and invalid UTF-8 removed, 64 bytes, and `pc` omitted when empty.
- No `ProtocolVersion` change in the diff.
- The CHANGELOG bullet is present under Unreleased with the `Server:` prefix.
- **NIT** `protocol.md`: update the "Cc/Cf" list if Zl/Zp are added, and fix the mDNS wording above.

## Tests
`pcname_test.go` is adequate. It covers cap boundaries, a rune straddling the cap, and a space after the cut. It also covers `pc` present and omitted for both `/v1/me` and the pair reply.
- Gap: nothing exercises whitespace-only input other than the mixed "all control" case. Minor.
