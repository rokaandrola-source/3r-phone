# 3R theme package (.3rtheme)

A theme is a single JSON file the admin uploads in the admin app and publishes to every install.
Nothing else ships: fonts come from the fonts already bundled in the app.

## File

Extension `.3rtheme`, UTF-8 JSON, at most 8 KB.

```json
{
  "format": "3rtheme",
  "version": 1,
  "id": "calm-sage",
  "name": "Calm Sage",
  "app": "phone",
  "colors": {
    "primary": "#8FAF9F", "onPrimary": "#FFFFFF",
    "background": "#FAFAF8", "surface": "#FFFFFF",
    "border": "#ECECE7", "text": "#1B1B1B",
    "textMuted": "#8A8A85", "accent": "#5E8574", "pillBg": "#EFF5F1"
  },
  "shape": { "cardRadius": 28, "innerRadius": 20, "borderWidth": 2, "dashedBorders": true },
  "fonts": { "family": "Tajawal", "regular": "Tajawal-Regular.ttf", "bold": "Tajawal-Bold.ttf" }
}
```

## Rules

Required: `format` = `3rtheme`, `version` = 1, `id` (a-z, 0-9, `-`, 1-32 chars), `name` (1-40 chars),
`app` = `phone`, and every key in `colors`.
- Every colour is `#RRGGBB`.
- `cardRadius` and `innerRadius` are 0-40; `borderWidth` is 0-4; `dashedBorders` is true/false.
- `fonts.family` must be a font family bundled in the app (`Tajawal` today); the two file names must be
  one of the bundled files. No font files travel inside the package.
- Unknown keys are ignored, so a newer package still loads on an older app.
- `version` greater than the app supports is rejected with "الإصدار ده أحدث من التطبيق".

## Validation and rollback

- The admin app validates on upload and shows the reason in Arabic if the file is refused.
- Every device validates again before applying: a bad file leaves the phone on the theme it already had.
- Each phone keeps the last theme that worked, so a broken or unreadable payload falls back automatically.
- The admin app keeps the last accepted theme and offers one-tap "رجوع" that publishes it back to everyone.
