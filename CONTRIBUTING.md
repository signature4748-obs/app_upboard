# Contributing to UP Board Arena

You can review Hindi and English content without installing Android Studio. Please check the licensing note in the README before submitting code or content.

## Report a question error

Open an issue with the class, subject, chapter key, question ID and language. Explain the discrepancy and cite a source by title, edition and page. Avoid scans, student records and private room codes. For confidential reports see [SECURITY.md](SECURITY.md).

## Check a change

1. Work on a separate branch. Keep one correction or behavior change per pull request.
2. Find chapter keys in `app/src/main/assets/syllabus.json`. Keep filenames and their matching directory index in sync. Preserve question IDs for existing items.
3. Check both translations, option order and the zero-based correctIndex. Explain why the selected answer is correct. Use only material you have permission to share.
4. Run `python3 tools/check_assets.py` from the project root. This checks catalog structure and filenames. It cannot verify facts or translations.
5. For UI changes, test both languages with fictional profiles. Include the Android version, steps and results. Label any untested behavior.

The Firestore tests in `firestore.test.js` use Node's test runner and @firebase/rules-unit-testing. With the dependency installed and a local Firestore emulator running on 127.0.0.1:8085, run `node --test firestore.test.js`. Use an isolated demo project only.
