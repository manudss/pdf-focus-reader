# PDF Focus Reader

Read a PDF newspaper, magazine or comic on Android, block by block. Pick the reading order and scroll through it instead of panning around a full-size page. The app works offline, without accounts or ads.

[Français](README.md) · [Presentation](https://manudss.github.io/pdf-focus-reader/index-en.html) · [Privacy policy](https://manudss.github.io/pdf-focus-reader/privacy-en.html)

## Read a document

1. Open a PDF or try the built-in fictional sample.
2. Choose a page mode: Auto, Newspaper, Book, Comics, Manga or Manual. Review any proposed blocks before applying changes.
3. Tap the blocks in the order you want. Hold one finger and slide to select several, hold two fingers and slide to remove, or double-tap a block to edit it. You can also add, merge, split or reorder blocks manually.
4. Tap **Read**. The chosen blocks appear in a continuous scroll. Text blocks fit the page width and pictures can be viewed whole. Use the page buttons, slider, overview or page swipe to navigate.

**Page only** hides the frames and numbers. **Show blocks** restores the view without changing your reading order. The app can resume where you left off. To practice the gestures again, go to **Menu > Replay tutorial**.

## Comics and manga

Preview the suggested panels before applying them. Comics mode orders panels left to right, Manga mode right to left. Use manual framing if irregular or borderless panels are missed. In the continuous view, tap a panel to see more detail, swipe sideways to explore it and vertically to continue reading. If the app detects speech balloons, tap a dotted outline to zoom in and tap again to return.

## Reading views

- **Original**: the PDF as it is. The source file never changes.
- **Cleaned**: reduces noise and slightly strengthens letters on scanned pages.
- **OCR text**: displays recognized text in an adjustable font size. Local recognition uses Tesseract with French and English models and PP-OCRv5. Enhanced OCR uses French spelling resources; compare uncertain passages with the raw text and original excerpt. OCR can make mistakes and does not translate PDFs.

**Interface language:** The app follows your Android language in English or French, with French as the fallback. On Android 13 or later, you can choose the app language in Android Settings. The app language does not change OCR models or document text.

## Privacy and limits

There is no app account, advertising or internet permission. The app keeps a private copy of the most recent PDF and your reading position locally, outside Android Backup. **Delete local document** removes the copy and reading order, not the original. **Share article** prepares an image locally and opens Android's share sheet so you choose if and where to send it. The examples and test captures contain only fictional material.

Very blurry scans and irregular layouts may need manual framing. Check important OCR text against the source. Imported PDFs can be up to 250 MB.

## Get the app

Install the stable app from [Google Play](https://play.google.com/store/apps/details?id=com.pdffocus.reader), or download a matching APK and its SHA-256 checksum from [GitHub Releases](https://github.com/manudss/pdf-focus-reader/releases). PDF Focus Test (`com.pdffocus.reader.test`) is a separate application. It does not replace the stable app or share its reading history.

## Build and test

- Android 8.0 or newer (API 26), JDK 17 and Android SDK 36.
- Kotlin, native Android views, PdfRenderer, Tesseract4Android and ONNX Runtime.

```sh
python3 scripts/localization/check-resources.py
./gradlew testDebugUnitTest lintDebug assembleDebug
```

GitHub Actions runs device tests in French and an English acceptance test on an Android emulator. CI retains screenshots of fictional documents. Debug APKs appear in `app/build/outputs/apk/debug/`. Do not commit signing keys.

The application and tests are under `app/`, the presentation site under `docs/`, and the workflows under `.github/workflows/`. See [third-party notices](https://github.com/manudss/pdf-focus-reader/blob/main/THIRD_PARTY_NOTICES.md) for components and licenses. Contributions go through a separate branch and pull request. The maintainer decides when to merge and when to publish to Google Play.
