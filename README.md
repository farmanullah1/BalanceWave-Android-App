# BalanceWave

**BalanceWave** is an offline-only mobile balance and Federal Excise Duty (FED) calculator for Pakistan, built with Kotlin and Jetpack Compose in a translucent **Liquid Glass** design language.

## Tax Model Decision & Formulas

Pakistan prepaid mobile recharges apply tax on a tax-inclusive basis by default. All arithmetic uses `BigDecimal` (`scale = 4` internal, `RoundingMode.HALF_UP`, rounded to `2` decimal places for display; never `Double`).

| Model | Formula (Forward: Recharge `A`) | Rs 100 Recharge |
| :--- | :--- | :--- |
| **15% Inclusive Divisor (Default)** | `net = A / 1.15`, `tax = A - net` | **Rs 86.96** balance / **Rs 13.04** FED |
| **13.5% Inclusive Divisor** | `net = A / 1.135`, `tax = A - net` | **Rs 88.11** balance / **Rs 11.89** FED |
| **13.5% Subtractive Deduction** | `net = A * 0.865`, `tax = A - net` | **Rs 86.50** balance / **Rs 13.50** FED |

### Reverse Mode (Desired Balance `N`)
- **Inclusive Divisor**: `recharge = N * (1 + rate)`
- **Subtractive**: `recharge = N / (1 - rate)`
- **Rounding**: Configurable in Settings:
  - **Whole Rupee Ceiling (Default)**: `setScale(0, RoundingMode.CEILING)` so the user always receives *at least* their target balance (e.g., `87 * 1.15 = 100.05 -> Rs 101`).
  - **2 Decimal Places**: `setScale(2, RoundingMode.HALF_UP)` (e.g., `87 * 1.15 = Rs 100.05`).

## Swapping Tax Rates or Carrier Prefixes

- **Tax Rates & Models**: Defined in a single source of truth at `app/src/main/java/com/example/core/TaxConfig.kt` (`TaxPreset` and `TaxConfig`). Adding or changing a rate requires editing only `TaxPreset`.
- **Carrier Prefixes**: Defined declaratively in `app/src/main/assets/carriers.json` (`Jazz`, `Zong`, `Ufone`, `Telenor`, `SCOM`). 4-digit prefixes are matched before 3-digit prefixes, and an automated unit test enforces that no prefix maps to two carriers. Unknown prefixes render a neutral **Unknown network** chip.

## One-Screen Demo Flow

1. **Launch**: Theme (`System` / `Light` / `Dark`) loads synchronously from DataStore before the first frame with zero flicker.
2. **Enter Amount**: Tap digits on the built-in Liquid Glass keypad (or quick-preset chips `100`, `500`, `1,000`). After a `250 ms` debounce, a `750 ms` shimmer skeleton resolves into a staggered animated breakdown (`Amount -> FED -> Net Balance`).
3. **Optional Network Detection**: Focus the mobile number field and enter `03001234567`, `3001234567`, `+923001234567`, or `00923001234567`. The carrier chip springs into view and dynamically tints the ambient sine-wave canvas. Phone numbers are never stored or logged.
4. **Reverse & Copy**: Switch the top segmented pill to **Balance -> Recharge** for instant recalculation without skeleton delay, then tap **Copy breakdown** for confirmation haptics and a floating `"Copied"` toast.
5. **Settings**: Tap the top-right tune button to switch theme, FED tax model, or reverse-mode rounding, view privacy & non-affiliation disclosures, or open **Error Log & Diagnostics**.

## Offline Error Log & Diagnostics

- **Automatic Capture**: `CrashHandler` (`UncaughtExceptionHandler`) records fatal crashes synchronously before delegating, while repositories and ViewModels log non-fatal warnings and errors into a local Room SQLite database (`ErrorDatabase`, capped at `100` rolling entries via `@Transaction`).
- **Diagnostic Metadata & Classification**: Every entry captures the UTC/local timestamp, app version, device model, Android OS/API version, error message, stack trace, sanitized context, classified likely cause (`APP`, `DEVICE`, `NETWORK`, `THIRD_PARTY`, `UNKNOWN`), severity (`INFO`, `WARNING`, `ERROR`, `FATAL`), status (`OPEN`, `INVESTIGATING`, `RESOLVED`), and sanitized reproduction breadcrumbs.
- **Privacy-First Sanitization & Sharing**: `LogSanitizer` scrubs Pakistani phone numbers, emails, bearer/API tokens, and long numeric identifiers before storage, clipboard copy, or export. Users can search, filter by severity/cause/status, toggle status, clear all logs with confirmation, or share sanitized `.json` and `.txt` reports via scoped `FileProvider` URIs inside `cacheDir/exports/` with zero storage or network permissions.

## UI, Motion & Vector Assets

- **Liquid Glass Motion**: Scroll-reactive sine-wave parallax (`WaveBackground`), spring key-press compression (`LiquidGlassNumericKeypad`, `CopyPill`), pulsing focus indicator dots on active inputs, and spring-morphed result transitions (`AnimatedContent`), all honoring `LocalReduceMotion`.
- **Custom Vector Iconography**: Custom monochrome adaptive launcher layer (`ic_launcher_monochrome`), BalanceWave brand header mark, forward/reverse mode glyphs, non-trademarked geometric carrier emblems (`Jazz`, `Zong`, `Ufone`, `Telenor`, `SCOM`), and dedicated severity/cause/empty-state diagnostic vectors.
