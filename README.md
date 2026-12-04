# Sesli Sticker Studio

Android MVP for creating and archiving static WhatsApp-compatible WebP stickers.

## Features in this starter
- Android document picker for images.
- Center-crop to 512×512 and WebP encoding.
- Static sticker file-size guard (100 KB).
- Private local archive with delete action.
- WhatsApp sticker-pack ContentProvider and add-pack intent.
- Share video/audio files through Android's share sheet as ordinary media.
- GitHub Actions debug APK workflow.

## Important limitation
This version adds static WebP stickers to WhatsApp. Video/audio sharing is ordinary media sharing, not a native WhatsApp sound sticker. WhatsApp's published third-party sticker-pack API documents static and animated WebP packs; it does not document audio in sticker packs. This app does not emulate WhatsApp Web or request a WhatsApp account QR login.

## Sticker pack rules
3–30 stickers per pack; 512×512 WebP; static file max 100 KB; tray icon 96×96 PNG, max 50 KB. The app currently builds static packs only.

## Build
Push the project to the `main` branch. In GitHub, open Actions and download the `SoundStickerStudio-debug` artifact from a successful Android CI run.
