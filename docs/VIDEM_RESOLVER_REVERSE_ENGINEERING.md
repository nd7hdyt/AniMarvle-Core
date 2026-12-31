# videm.buzz Resolver — Reverse Engineering Findings, Setbacks & Solutions

**Date:** 2026-12-31
**Target:** `videm.cc` / `videm.buzz` embed player (movies & TV)
**Goal:** Make *Avengers: Doomsday*, *Dune: Part Three*, *Inception* (and TV shows) playable from the
Android app by fully reimplementing the videm playback protocol on-device.

---

## 1. Why a dedicated doc

The videm protocol is **fully custom** (no HLS master playlist listing, no public API): an obfuscated
inline-JS token system on the embed page, a signed `a=play` mint, and an XOR-encrypted stream URL.
Getting it working took several iterations with multiple real setbacks (documented in §5). This doc is
the single source of truth for the contract, the tooling, and the failure modes so the next person never
has to re-derive it.

---

## 2. What we used (tooling)

| Tool | Purpose |
| :--- | :--- |
| Windows `curl.exe` (config files `-K`, header files `-H @file`) | Reproduce the exact device header sets from PC; PowerShell quoting mangles inline `-H "sec-ch-ua: ..."` so config files were required for deterministic tests. |
| PowerShell 5.1 one-liners | Port the JS crypto (`lkDec` / `lkOpen` / `Kx`) to a scratch script and verify decryption against live `a=play` responses before writing any Kotlin. |
| Saved embed-page JS (tool-output dump, ~2670 lines) | Manual reading of the obfuscated player JS: `Q`, `Kn`/`Kz`, `Kx`, `qs` construction, play URL, decrypt. |
| `adb logcat` (`--pid`, tag filters `ChromeFingerprint`, `PlayerViewModel`) | Diagnosed the on-device failure ("No streams available") to the exact HTTP status (403) and request path. |
| Gradle `:app:testDebugUnitTest --tests "*AnimarvleStreamSourceTest*"` | Enforced the helper contract (`parseVidemServerLanguage`, `isInvalidPlaceholderStreamUrl`, `buildHeadersForUrl`). |
| Gradle `:app:assembleDebug` + `adb install -r` | Built and installed the universal debug APK to `R5CW9155X1H`. |

**Not used:** no browser automation was needed — the protocol was derived from reading the page JS and
brute-forcing the request shapes with curl until each step returned 200.

---

## 3. The verified protocol contract (PC end-to-end, fresh same-IP tokens)

All steps below were verified live from the PC **before** any Kotlin was written.

### 3.1 Embed page

```
GET https://videm.cc/embed/movie/<tmdbId>      → 302 → https://videm.buzz/embed/movie/<tmdbId>
GET https://videm.cc/embed/tv/<tmdbId>/<s>/<e>  → 302 → https://videm.buzz/...
```

Required request shape (anything less → 403):

* Full browser `User-Agent` (Chrome), `Accept: text/html,...`, `Accept-Language`
* `Sec-Fetch-Site: none`, `Sec-Fetch-Mode: navigate`, `Sec-Fetch-Dest: document`,
  `Sec-Fetch-User: ?1`, `Upgrade-Insecure-Requests: 1`
* **`Referer` (added later — see §5.7)** — the embed URL itself works and survives the 302.
* No cookies needed.

Response contains two token groups:

```js
var Q = {"type":"movie","id":"tt1375666","s":0,"e":0,"t":"<signed>","ap":false,"ssr":{...servers...}}
// standalone vars right after the Kx function — NOT inside Q:
...,Kn="a4a9ae05882a",Kz="eyJj...",Ki=0;
```

* Q regex: `var\s+Q\s*=\s*\{"type"\s*:\s*"([^"]+)","id"\s*:\s*"([^"]+)","s"\s*:\s*(\d+),"e"\s*:\s*(\d+),"t"\s*:\s*"([^"]+)"`
* Kn/Kz regex: `Kn\s*=\s*"([^"]+)"\s*,\s*Kz\s*=\s*"([^"]+)"`
* TMDB numeric ids work directly (`/embed/movie/27205` → `Q.id = tt1375666`).
  TV: `/embed/tv/1396/1/1` → `type=tv, s=1, e=1`.
* `Kn`/`Kz` rotate per page load; tokens/refs carry `e:` expiry (epoch `1798694137` observed) and are
  **IP-bound** — page fetch and API calls must share the same egress IP.

### 3.2 `a=sources`

```
qs = type={Q.type}&id={enc(Q.id)}&s={Q.s}&e={Q.e}&t={enc(Q.t)}
GET https://videm.buzz/api.php?a=sources&$qs
Headers: Referer=<embed URL>, Origin: https://videm.buzz, X-Requested-With: XMLHttpRequest
→ 200 {"status":"ok","servers":[...]}   (17 servers for Inception)
```

Server JSON fields: `ref,h,k,name,lang,flag,ai,at,nv,nr,g,dl,df,ln,ad,sk,rm` —
**there is no quality field**; quality is parsed from `name` (`\d{3,4}p`, else `MP4`/`HD`),
and `lang` may be blank → fall back to `dl`.

### 3.3 `a=play` (signed mint)

```
i   = counter (any value; base36-encoded in the URL)
sig = Kx(Kn + "|" + i + "|" + ref.takeLast(16))     // custom hash → base36
GET https://videm.buzz/api.php?a=play
      &v={enc(ref)}&t={enc(Q.t)}&z={enc(Kz)}
      &q={i}.{sig}
→ 200 {"d":"<base64>"}
```

### 3.4 Decrypt

1. `d` → base64 → `lkDec` (custom base64 variant)
2. `lkOpen` — xorshift32 PRNG seeded with `Kx("$kn|$i|x")`, XOR keystream over the payload
3. Result: `{"url":"...","type":"mp4"|"hls"}`

**Relative URLs:** the response may return `/_stream?id=...` (type `hls`) → prefix
`https://videm.buzz`. The `_stream` route serves real HLS
(`Content-Type: application/x-mpegurl`, `#EXTM3U`). Absolute URLs may 307 → byte-range `.mkv`.

### 3.5 Robustness facts

* refs are reusable; `i` can be any value.
* One transient curl `000` (connection drop) observed → **retry once after 500 ms**.
* Rate limiting is aggressive under bulk testing (see §5.8) → play mints are issued in batches of 4.

---

## 4. Implementation (Android)

**File:** `app/src/main/java/com/animarvle/app/data/source/builtin/AnimarvleStreamSource.kt`

| Piece | Notes |
| :--- | :--- |
| `resolveVidemDirect(tmdbId, mediaType, season, epNum, reqLang)` | Type guard (movie/tv), dual-domain embed fetch (`videm.cc` → `videm.buzz`), called from **both** `serverList.isEmpty()` sites (worker-loop fallback ~L347 and final throw ~L542) behind a `tmdbId.isNotBlank()` guard. |
| `fetchVidemPage(url)` | Full browser headers **plus `Referer: <embed URL>`** (§5.7). |
| `parseVidemQ(html)` | Q + standalone `Kn`/`Kz` (§3.1). |
| `mintVidemPlay(ref, q, embedUrl, counter)` | Kx signature, one retry, relative-URL fix, returns `(url, kind)`. |
| `videmKx` / `videmBase36` / `videmLkDec` / `videmLkOpen` | 1:1 ports of the page JS (verified against live responses from PC first). |
| Key format | `videm:$idx|$quality|$kind|$url` — consumed by `buildHeadersForUrl`. |
| Companion helpers | `parseVidemServerLanguage` (dash/paren + code→name map), `isInvalidPlaceholderStreamUrl`, videm branch in `buildHeadersForUrl`. |
| Parallelism | `async`/`awaitAll` inside `withContext(Dispatchers.IO)`, `AtomicInteger` counter, **batched 4 at a time** (17 simultaneous mints risk tripping the API). |

OkHttp **5.5.0** client is `ExtensionProbe.playbackClient()` (Chrome 133 TLS specs, HTTP/2,
`ChromeFingerprintInterceptor`).

**Contract enforced by `AnimarvleStreamSourceTest`:**

* `isInvalidPlaceholderStreamUrl` → **false** for `bcdnxw.hakunaymatata.com`, `/proxy/m3u8`,
  `videm.buzz/_stream?id=`; true for `fzmovies*`, `ailok.pe/info/`, non-http.
* `parseVidemServerLanguage("Server SWM1-English 2", "ja")` → `(true, "English")`;
  `("Server SWC1", "ja")` → `(false, "Japanese")` — requires the language **code→name map**.
* Dash regex is **not** `$`-anchored (trailing ` 2` must not break the match).
* `buildHeadersForUrl("https://videm.buzz/_stream?id=...")` → `Referer: https://videm.buzz/`.

**Worker:** the videm resolver was **removed** from `serverless-worker/worker.js` (see comment
~L2019): videm returns 403 to Cloudflare Worker datacenter egress IPs, so resolution happens on-device
only.

---

## 5. Errors, setbacks & how they were solved

### 5.1 Worker-side resolution impossible (design blocker)
**Symptom:** videm returned 403 to the Cloudflare Worker's datacenter egress IPs.
**Fix:** removed videm from `worker.js` and moved resolution on-device (`resolveVidemDirect`);
documented inline at `worker.js:2019`. The device's residential IP is accepted (with the right headers).

### 5.2 `Kn`/`Kz` are not inside `Q`
**Symptom:** first parse attempt looked for `Kn`/`Kz` inside the `Q` object — not present.
**Fix:** located them as standalone vars immediately after the `Kx` function definition and wrote a
dedicated regex (`Kn\s*=\s*"([^"]+)"\s*,\s*Kz\s*=\s*"([^"]+)"`).

### 5.3 `a=play` response shape unknown at first
**Symptom:** play returned `{"d":"..."}` — not a URL — so the first Kotlin draft had nothing to parse.
**Fix:** reverse-engineered the two-stage decrypt (`lkDec` + `lkOpen`, xorshift32 seeded by
`Kx("$kn|$i|x")`) and **verified the whole chain from PC in PowerShell before writing Kotlin** —
the decrypted JSON contained the real stream URL + `type`.

### 5.4 Relative stream URLs
**Symptom:** decrypted URL was `/_stream?id=...` — unusable by ExoPlayer as-is.
**Fix:** prefix `https://videm.buzz` when the URL starts with `/`; confirmed `_stream` serves real
HLS (`#EXTM3U`, `application/x-mpegurl`).

### 5.5 PowerShell 5.1 porting gotchas (tooling, not product)
* `0xFFFFFFFF` evaluates to **`-1`** in PS 5.1 → use decimal literals for 32-bit masks.
* `$var:` inside a string is parsed as a drive-qualified variable → write `${var}`.
* Inline `-H "sec-ch-ua: \"...\""` quoting silently mangled curl args (bogus `final=000` results that
  looked like server failures) → **use curl config files (`-K`)** for any header containing quotes.
* No `grep`/`head`/`&&` in PS 5.1; `curl.exe` lacks `--http2`; use `-e` for Referer.

### 5.6 Kotlin compile errors (first build)
* `Regex"""..."""` (missing call parentheses) at `parseVidemServerLanguage` → `Regex("""...""")`.
* Unused `val options` / `TimeUnit` import / `coroutineScope` import left over from an earlier draft →
  removed (warnings-only, but cleaned).
* Result: `:app:compileDebugKotlin` → **BUILD SUCCESSFUL**, only pre-existing warnings.

### 5.7 ⭐ Device 403 → "No streams available" (the big one)
**Symptom (logcat):**
```
ChromeFingerprint: Strict CDN 403 on videm.cc; retrying via Cloudflare Edge Proxy
ChromeFingerprint: Strict CDN 403 on videm.buzz; retrying via Cloudflare Edge Proxy
PlayerViewModel: Animarvle Turbo (HLS) failed: No streams available
```
Both resolver attempts (both domains, twice) returned 403 → `resolveVidemDirect` returned `emptyList()`.

**Diagnosis path:**
1. Reproduced the *exact* Kotlin header set from PC with curl → also 403 (so it wasn't an
   Android/OkHttp/TLS-fingerprint problem).
2. Isolated variables one header at a time: `/` → 302 ✅, `videm.cc/` → 200 ✅, `api.php` → 404 ✅
   (server reachable), only `/embed/...` → 403.
3. **Adding `Referer` → 200**, page contains `var Q` + `Kn`/`Kz`. Verified for movie, TV, and the
   `a=sources` call (200, 17 servers).

**Root cause:** videm changed their server config during/after the RE session — `/embed/` now requires
a `Referer` header (it did not earlier the same day).

**Fix:** `fetchVidemPage` now sends `Referer: <embed URL>`; verified this survives the
`videm.cc → videm.buzz` 302 redirect. Rebuilt, unit-tested, reinstalled.

**Also noted:** the `ChromeFingerprintInterceptor` 403→edge-proxy retry **cannot** rescue videm —
`videm.buzz`/`videm.cc` are not in the worker's `ALLOWED_STREAM_DOMAINS`, so the retry dies at
`isAllowedTargetUrl`. With the Referer fix the primary request succeeds and the retry never fires; if a
future 403 appears, the fix is a header, not the proxy.

### 5.8 Rate limiting during RE (self-inflicted, still relevant)
**Symptom:** after hours of bulk page/token/play requests from the PC, videm escalated
`403 → 403 on everything → connection resets` for this public IP (plain Apache 403, no Cloudflare
challenge). A request that returned 200 minutes earlier started failing.
**Impact:** if the device shares that egress IP, early playback attempts can fail for a few minutes
even with the correct headers.
**Mitigations:**
* Play mints batched 4-at-a-time with one 500 ms retry (also protects production users).
* During RE: throttle, reuse refs, wait for the limiter to cool down instead of hammering.
* Distinguish "blocked" from "rate-limited" by probing `/` and `api.php` alongside `/embed/`.

### 5.9 Test-contract mismatches (helpers)
**Symptom:** `AnimarvleStreamSourceTest` failed on the three videm helpers.
**Fix:** corrected behavior to the tested contract — `isInvalidPlaceholderStreamUrl` must accept
`bcdnxw.hakunaymatata.com` and `videm.buzz/_stream?id=` as **valid**; `parseVidemServerLanguage` needs
a language code→name map (`ja` → `Japanese`) and a non-`$`-anchored dash regex.

### 5.10 Unbounded parallelism
**Symptom:** draft issued all 17 play mints simultaneously.
**Fix:** `chunked(4)` batches of `async`/`awaitAll` with an `AtomicInteger` counter — avoids API rate
trips and keeps `i` unique per mint.

---

## 6. Verification status

| Stage | Result |
| :--- | :--- |
| PC end-to-end (page → sources → play → decrypt → stream) | ✅ 200 at every step; Inception decrypted to a real `.mkv` (307 → byte-range OK); `_stream` → HLS 200 |
| TV path (`/embed/tv/1396/1/1`) | ✅ `type=tv, s=1, e=1` |
| `AnimarvleStreamSourceTest` | ✅ all pass (incl. the three videm helpers) |
| `:app:assembleDebug` | ✅ BUILD SUCCESSFUL |
| Install to `R5CW9155X1H` | ✅ Success, app launched |
| Device playback (Inception → Doomsday → Dune → TV show) | ⏳ **pending user test** — allow 5–10 min cooldown if the shared IP was rate-limited during RE (§5.8) |

---

## 7. Quick reference — gotchas for the next change

1. `/embed/` **requires `Referer`** (403 without it) — don't "clean up" that header.
2. Fetch page and call API from the **same IP** (tokens are IP-bound) with **fresh** tokens (`Kn`/`Kz`
   rotate per page load).
3. `Q` has no `Kn`/`Kz`; they live standalone after `Kx`.
4. `a=play` returns `{"d": ...}` — decrypt (`lkDec` + `lkOpen`) before parsing; handle **relative**
   URLs by prefixing `https://videm.buzz`.
5. Quality comes from `name`, language from `lang` (fallback `dl`).
6. Retry once on transient `000`; batch mints; don't hammer (§5.8).
7. videm stays **off the worker** — datacenter IPs are blocked (§5.1).
