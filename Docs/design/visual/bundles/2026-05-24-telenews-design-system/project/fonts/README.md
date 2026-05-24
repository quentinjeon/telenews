# Fonts

TeleNews uses **Geist** (sans) and **Geist Mono** (mono), loaded via Google Fonts.

In the source codebase they're loaded server-side with `next/font/google`. In this design system they're loaded via the `@import` URL at the top of `colors_and_type.css`:

```
https://fonts.googleapis.com/css2?family=Geist:wght@400;500;600;700&family=Geist+Mono:wght@400;500&display=swap
```

No local font files are shipped — Google Fonts serves them with the right weights and subsetting for Korean fallback (Korean glyphs fall through to the OS, which is fine on macOS/Win/Android where `Apple SD Gothic Neo` / `Malgun Gothic` / `Noto Sans KR` provide identical financial-UI feel).

**Variables exposed:**

- `--font-sans: "Geist", …`
- `--font-mono: "Geist Mono", …`

If you need to use the system offline, download from <https://vercel.com/font/geist> and self-host. The visual result is identical.
