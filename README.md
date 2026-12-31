# Kharcha Pani 💰

A simple, private Android app for tracking your daily expenses — with proper categories, receipt/screenshot attachments, and a monthly dashboard.

**100% offline.** No internet permission, no accounts, no analytics. All data lives on your phone (SQLite + private app storage).

## Screens

| Dashboard | Add expense | Yearly overview |
|---|---|---|
| ![Dashboard](docs/screenshots/dashboard.png) | ![Add expense](docs/screenshots/add_expense.png) | ![Yearly](docs/screenshots/yearly.png) |

## Features

### 📊 Dashboard
- Month navigator (‹ ›) — browse any month
- Total spent for the month, average per day, expense count
- Per-category breakdown with proportional color bars
- Full list of the month's expenses

### 📅 Yearly overview (⋮ menu)
- Year navigator (‹ ›) — browse any year
- Total spent for the year + expense count
- Per-category totals for the whole year, with proportional bars

### ➕ Add / edit expense
- Amount input with validation
- **10 categories**: 🍔 Food & Dining, 🛒 Groceries, 🚌 Transport, 🧾 Bills & Utilities, 💊 Health, 🎬 Entertainment, 🛍️ Shopping, 📚 Education, 🎁 Gifts, 📦 Other
- Date picker (defaults to today)
- Optional note
- **Receipt / screenshot attachment** — capture with the camera or pick from the gallery; images are downscaled (≤1600px, JPEG 85%) and stored in private app storage. Tap the preview to view full-screen.

### 🗑️ Manage
- Tap any expense to edit it (amount, category, date, note, attachment)
- Long-press to delete — attached images are cleaned up automatically

## Tech stack

- **Kotlin** + AndroidX (AppCompat only — no other third-party dependencies)
- SQLite via `SQLiteOpenHelper` (no ORM)
- `FileProvider` for camera capture
- minSdk 24 (Android 7.0), targetSdk 34
- No internet permission — the app cannot touch the network

## Build

Requires JDK 17 and the Android SDK (compileSdk 34). This project was built with the toolchain in `~/android-dev` (JDK 17 + Gradle wrapper 8.9 + SDK platform 34).

```bash
cd DailyExpenses
export JAVA_HOME=/path/to/jdk17   # e.g. /Users/amittamse/android-dev/jdk17/Contents/Home
./gradlew assembleDebug
```

The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

> `local.properties` (git-ignored) must point `sdk.dir` at your Android SDK.

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy the APK to your phone and open it (allow "install unknown apps" if prompted).

## Project structure

```
app/src/main/java/com/dailyexpenses/app/
├── MainActivity.kt              # Dashboard: month nav, totals, category bars, expense list, ⋮ menu
├── YearlyActivity.kt            # Yearly overview: year nav, year total, per-category totals
├── AddExpenseActivity.kt        # Add/edit form: chips, date picker, camera/gallery attachment
├── ImageViewerActivity.kt       # Full-screen receipt viewer
├── data/ExpenseDb.kt            # SQLite storage + month-range queries
├── model/Expense.kt             # Data model
└── util/
    ├── Categories.kt            # Built-in category list (emoji, name, color)
    ├── Receipts.kt              # Image import: downscale + JPEG compress into private storage
    └── Formatting.kt            # $ currency formatting
```

### Data storage
- Expenses: `databases/expenses.db` (SQLite)
- Attachments: `files/receipts/` (private app storage, JPEG)
- Dates are stored as epoch-day numbers computed with a noon-trick so month filtering is timezone-safe.

## Roadmap ideas

- Custom categories
- Monthly export (CSV) / backup & restore
- Budgets per category
- Charts (pie/bar trends across months)

## License

MIT — see [LICENSE](LICENSE).