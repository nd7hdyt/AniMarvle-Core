# MIRU_EXTENSION_SDK_RESEARCH_AND_INTEGRATION.md — Architecture & Evaluation of Miru Go (Scriggo) Extension SDK for Animarvle-AniLab

Scope: **Architectural analysis and evaluation** of the Miru Go Extension SDK, its Scriggo execution model, network/TLS impersonation architecture, and feasibility of porting or integrating Miru extensions and extractors into **Animarvle-AniLab**.  
Primary documentation sources fetched and analyzed:
- `https://appdevelpo.github.io/docs/en/developer/go/sdk-api-reference/` (`sdk-api-reference`)
- `https://appdevelpo.github.io/docs/en/developer/go/1-get-started/` (`1-get-started`)
- `https://appdevelpo.github.io/docs/en/developer/go/2-detail-usage/` (`2-detail-usage`)
- `https://appdevelpo.github.io/docs/en/developer/go/3-running-native/` (`3-running-native`)
- `https://appdevelpo.github.io/docs/en/developer/go/4-running-scriggo/` (`4-running-scriggo`)
- `https://appdevelpo.github.io/docs/en/developer/2-extension/` (`2-extension`)
- `https://appdevelpo.github.io/docs/en/developer/5-data/` (`5-data`)

Evidence tags follow project rules: `[V]` verified by upstream documentation or codebase inspect, `[I]` inferred, `[?]` unknown/untested.

---

## 1. Executive Summary

[Miru](https://github.com/miru-project/miru-app) is an open-source, multi-platform media client written in Flutter with a core daemon ([`miru-core`](https://github.com/miru-project/miru-core)) handling extensions and streaming proxies. 

Miru operates a **dual-runtime extension subsystem**:
1. **JavaScript V2 Runtime**: Powered by [Goja](https://github.com/dop251/goja) (pure-Go ECMAScript engine) `[V]`.
2. **Go Runtime**: Powered by [Scriggo](https://github.com/open2b/scriggo) (embeddable Go template and scripting interpreter) `[V]`.

The Go SDK allows extension authors to write scrapers in Go syntax (`.go` files) that run without compiling to native platform binaries. The runtime executes requests through a localhost proxy daemon powered by `bogdanfinn/tls-client`, impersonating Chrome's TLS fingerprint (`chrome_133`) to bypass anti-bot and Cloudflare protections `[V]`.

---

## 2. Core Architecture & Runtime Mechanics

### 2.1 Metadata Header (`// ==MiruExtension==`)
Every extension file (.go or .js) declares Tampermonkey-compatible metadata at the top:
```go
// ==MiruExtension==
// @name         Example Provider
// @version      v0.1.0
// @author       Author
// @lang         all
// @icon         https://example.com/icon.png
// @package      example.provider
// @type         bangumi
// @webSite      https://example.com/
// @apiVersion   2
// ==/MiruExtension==
```
- `@package`: Unique identifier matching file name (without `.go` or `.js`) `[V]`.
- `@type`: Content type: `bangumi` (Anime/Video), `manga` (Comics/Images), `fikushon` (Web Novels), or `all` (multi-media) `[V]`.
- `@apiVersion`: `2` (modern standard; V1 returned playback shapes directly in `watch`, whereas V2 decouples mirror discovery from playback resolution) `[V]`.

### 2.2 Entry Points & Function Signatures
Extensions export top-level functions that the host invokes dynamically by name `[V]`:
- `Load()`: Optional initial registration (e.g. `sdk.RegisterSetting`).
- `Latest(pkg string, page int) ([]sdk.ExtensionListItem, error)`: Fetches recently updated media.
- `Search(pkg string, kw string, page int, filter sdk.Filter) ([]sdk.ExtensionListItem, error)`: Keyword search with typed filter values.
- `Detail(pkg, url string) (*sdk.ExtensionDetail, error)`: Fetches media details, descriptions, and episode groups.
- `Watch(pkg, url string) (*sdk.ExtensionWatch, error)`: Returns mirror/server list (`WatchList`).
- `Mirror(pkg, url string) (*sdk.ExtensionBangumiWatchMirror, error)`: Resolves concrete playback shape for chosen mirror.

### 2.3 The V2 Two-Phase Playback Model (`Watch` $\rightarrow$ `Mirror`)
In contrast to Tachiyomi/Aniyomi which resolve video links in a single pass (`fetchEpisodeList` + `fetchVideoList`), Miru V2 separates discovery from stream extraction `[V]`:
1. **`Watch()`**: Returns groups of mirrors (`sdk.ExtensionWatch` containing `[]sdk.ExtensionMirrorGroup`). The client renders the server selector immediately without requesting video streams.
2. **`Mirror()`**: Called only when the user taps or chooses a specific server. Returns `sdk.ExtensionBangumiWatchMirror` holding the final stream URL, subtitles, headers, and `TLSConfig`.

### 2.4 Browser TLS Impersonation & Proxy Daemon
- **The Problem**: Standard Go `net/http` and Java `OkHttpClient` produce distinct TLS ClientHello signatures (ciphers, extensions, curves, JA3/JA4) that Cloudflare, Akamai, and DataDome reject with 403 Forbidden `[V]`.
- **The Solution**: Miru embeds `github.com/bogdanfinn/tls-client` in its backend daemon.
- **`sdk.Fetch` with `TLSConfig`**:
  ```go
  tls := &sdk.TLSConfig{
      Profile:            "chrome_133",
      UserAgent:          "Mozilla/5.0 ...",
      DisableRedirect:    false,
      InsecureSkipVerify: true,
  }
  body, status, errStr := sdk.Fetch(url, "GET", headers, "", tls)
  ```
- **Mirror Auto-Proxy**:
  When `TLSConfig` is attached to `ExtensionBangumiWatchMirror`, the host core automatically rewrites the stream URL and subtitle URLs into a localhost proxy:
  `http://127.0.0.1:3000/proxy/video.m3u8?__u=<base64-url>&__h=<base64-headers>`
  The video player communicates only with `127.0.0.1`; the backend proxy daemon issues upstream requests using `tls-client` with the `chrome_133` fingerprint `[V]`.

### 2.5 Scriggo Runtime Limits & State Lifecycle
- **Stateless VM Execution**: Every entry-point invocation spawns a fresh `ScriggoVM`. Local and package-level global variables are wiped between calls `[V]`.
- **Cache Primitive**: Cross-call state (e.g. login tokens, session cookies) must be persisted using `sdk.SaveCache(key, val)` / `sdk.GetCache(key)` backed by a host-level `sync.Map` `[V]`.
- **Scriggo Language Subset**:
  - No method declarations on structs (`func (s *Struct) Method()` is forbidden; only package-level functions) `[V]`.
  - No custom interface definitions (`type Foo interface{}` is forbidden) `[V]`.
  - No `unsafe` or `runtime` imports `[V]`.
  - Restricted to 153 pre-compiled host packages (e.g. `net/url`, `regexp`, `encoding/json`, `goquery`, `tls-client`) `[V]`.
  - Performance limits per function: 127 registers each for int/float/string/general; 256 unique function calls/types `[V]`.

---

## 3. Direct Architectural Comparison: Miru vs. Animarvle-AniLab

| Dimension | Miru Architecture | Animarvle-AniLab Architecture | Compatibility & Technical Assessment |
| :--- | :--- | :--- | :--- |
| **Extension Subsystem** | Dual-runtime: Go ([Scriggo](https://github.com/open2b/scriggo)) + JS ([Goja](https://github.com/dop251/goja)). | Multi-engine enum in `AvailableExtension.kt`: `ANIYOMI`, `MANGAYOMI`, `CLOUDSTREAM`, `SORA`. Aniyomi uses DEX/APK loading via `TachiyomiAnimeSource.kt`. | Animarvle can adopt Miru's JS V2 extensions cleanly using an embedded JavaScript runtime (e.g., QuickJS). Running Go Scriggo on Android would require embedding a Go binary via Gomobile or JNI `[I]`. |
| **Stream Extraction** | Two-phase: `Watch()` returns mirror names $\rightarrow$ `Mirror()` extracts HLS/MP4 link on user selection. | Single-phase: `loadLinks()` extracts all streams upfront and exposes `AnimarvleStreamSource` (`[Spiral]`, `[Turbo]`, `[FastX]`). | Adopting Miru's two-phase resolution (`Watch` $\rightarrow$ `Mirror`) would save bandwidth and eliminate rate-limiting from resolving inactive server links `[I]`. |
| **Anti-Bot & CDN Bypass** | Localhost Go Daemon (`http://127.0.0.1:3000/proxy/...`) with `bogdanfinn/tls-client` spoofing `chrome_133`. | Cloudflare Worker Edge Relay (`serverless-worker/worker.js`) + OkHttp `CloudflareInterceptor` (`ExtensionProbe.kt`). | **High synergy.** Animarvle already runs an edge relay with TweetNaCl decryption, `/proxy/m3u8` playlist rewrites, and `/proxy/video` range streaming `[V]`. Miru's TLS fingerprinting logic can be applied to edge workers or proxy relays. |
| **Supported Content Types** | Anime (`bangumi`), Manga (`manga`), Novels (`fikushon`), Torrents (`magnet`, `torrent`). | Movies, Series, Anime (`MediaCategory.kt`), with built-in VidLink/TMDB catalog. | Miru's first-class support for torrent/magnet playback passthrough provides an architectural reference if Animarvle adds BitTorrent streaming `[I]`. |
| **Filter Architecture** | Typed union `FilterDefinition` with builders (`NewSelect`, `NewMultiSelect`, `NewRange`). | Android native ChipGroup and Dialog filters. | Miru's filter builder schema can serialize search filter capabilities cleanly across remote extensions `[I]`. |

---

## 4. Actionable Implementation Opportunities for Animarvle-AniLab

### Track 1: Scraper Logic Porting (Miru $\rightarrow$ Animarvle Cloudflare Worker / Kotlin)
- Miru's extension repositories contain actively maintained, high-performance extractors for major streaming hosts (e.g., HiAnime, Zoro, KissKH, Bilibili, VidLink, SuperStream).
- Because Miru Go extensions are constrained by Scriggo to simple top-level functions and standard regex/DOM parsing, their algorithms can be ported 1:1 into:
  1. Animarvle's Cloudflare Worker (`serverless-worker/worker.js`) as JavaScript extractors.
  2. Animarvle's native Kotlin providers (`TachiyomiAnimeSource.kt` / `ExtensionFeedRepository.kt`).

### Track 2: Miru JS V2 Extension Support in Animarvle
- Miru's V2 JavaScript extensions run standard ECMAScript code and return standard JSON shapes (`ListItem`, `Detail`, `Watch`, `BangumiWatch`).
- Animarvle could add `MIRU` to `ExtensionEngine` in `AvailableExtension.kt`:
  ```kotlin
  enum class ExtensionEngine(val label: String) {
      ALL("All"),
      MANGAYOMI("Mangayomi"),
      ANIYOMI("Aniyomi"),
      CLOUDSTREAM("Cloudstream"),
      SORA("Sora"),
      MIRU("Miru"), // Supported via embedded QuickJS or WebView bridge
  }
  ```
- An embedded JavaScript runtime (e.g., [QuickJS-Android](https://github.com/cashapp/zipline) or `Android JavaScriptEngine`) can execute Miru `.js` extensions directly on Android without native Go toolchains.

### Track 3: Enhancing Anti-Bot & CDN Resilience (Chrome 133 Fingerprinting)
- In `ExtensionProbe.kt`, certain Cloudflare-protected CDNs return HTTP 403 to OkHttp even with valid cookies, because OkHttp's TLS ClientHello handshake does not match Chrome.
- Miru bypasses this by configuring `bogdanfinn/tls-client` with `Profile: "chrome_133"`.
- In Animarvle, for providers where OkHttp fails, we can proxy manifest and chunk requests through our Cloudflare Worker (`/proxy/m3u8` and `/proxy/ts`), which executes requests from Cloudflare's own ASN, avoiding bot-block triggers `[V]`.

### Track 4: Two-Phase Stream Resolution Optimization
- Currently, when Animarvle loads an episode with multiple server options, it attempts to resolve all server streams at once.
- On slow connections or heavily rate-limited hosters, this causes startup delay.
- Adopting Miru's deferred resolution pattern—showing the server chips immediately from `Watch()`, and only invoking `Mirror()` when the user clicks a server—will accelerate player startup time.

---

## 5. Security & Stability Considerations

1. **Memory & Lifecycle Safety**:
   - In Miru, extensions cannot spawn background goroutines that outlive the request because the Scriggo VM terminates immediately.
   - Any ported extractors in Animarvle must run under strict Kotlin Coroutine timeouts (`withTimeout(15000L)`) to prevent hanging network calls.
2. **CORS & Hotlink Protection**:
   - Streams requiring custom `Referer` or `Origin` headers must be proxied through our edge worker or passed with ExoPlayer's `DefaultHttpDataSource.Factory().setDefaultRequestProperties(headers)`.
3. **Torrent / Magnet Safety**:
   - If torrent support is evaluated in the future, streaming torrents directly on mobile requires sequential piece downloading and native libtorrent integration, which should remain optional to preserve lightweight app size.

---

## 6. Document History
- **2026-11-21**: Initial documentation created following deep audit of Miru Go SDK and related developer specifications. Recorded in `docs/DECISIONS.md` under Decision 53.
