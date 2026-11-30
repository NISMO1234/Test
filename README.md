# مرتب‌ساز قسمت‌ها (EpisodeNamer)

ابزار آفلاین برای استانداردسازی نام فایل‌های قسمت‌های سریال.

```
Vikings.S01E13.1080p.WEB-DL.x265.mkv        →  Vikings S01E13
Vikings.Season.2.Episode.05.HEVC.mkv        →  Vikings S02E05
```

## اجرا
1. پوشهٔ پروژه را در **Android Studio** باز کنید (File ▸ Open).
2. منتظر بمانید Gradle Sync تمام شود (بار اول، Gradle و کتابخانه‌ها دانلود می‌شوند).
3. دکمهٔ Run ▸ روی شبیه‌ساز یا گوشی (Android 8.0 / API 26 به بالا).
4. تست‌ها: روی پوشهٔ `app/src/test` راست‌کلیک ▸ Run Tests.

## ساختار
```
app/src/main/java/com/example/episodenamer/
├── domain/   منطق خالص (بدون وابستگی به Android) – قابل تست با JUnit
│   ├── EpisodeParser.kt    تشخیص فصل/قسمت با Regex
│   ├── RenameEngine.kt     تبدیل، مرتب‌سازی، تشخیص تکراری
│   ├── EpisodeId.kt · RenameModels.kt · DigitNormalizer.kt
├── ui/       Jetpack Compose + Material 3
│   ├── MainViewModel.kt    وضعیت صفحه (با SavedStateHandle)
│   ├── MainScreen.kt       صفحهٔ اصلی
│   └── theme/
├── util/     کلیپ‌بورد، خواندن نام فایل انتخاب‌شده، ارقام فارسی
└── MainActivity.kt
```

## افزودن فرمت جدید
در `EpisodeParser.kt` یک `Regex` جدید بنویسید (گروه ۱ = فصل، گروه ۲ = قسمت)،
به زنجیرهٔ `parse()` اضافه کنید و یک تست در `EpisodeParserTest.kt` بنویسید.
