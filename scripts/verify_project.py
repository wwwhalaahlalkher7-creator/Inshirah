#!/usr/bin/env python3
"""Validate Inshirah v0.9.4 toolchain, offline Quran audio, Mushaf pages, search, prayer, and compatibility policy."""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def read(relative: str) -> str:
    path = ROOT / relative
    if not path.is_file():
        raise RuntimeError(f"Required file is missing: {relative}")
    return path.read_text(encoding="utf-8")


def require(condition: bool, message: str) -> None:
    if not condition:
        raise RuntimeError(message)


def main() -> int:
    app = read("app/build.gradle.kts")
    lint_config = read("app/lint.xml")
    props = read("gradle.properties")
    wrapper = read("gradle/wrapper/gradle-wrapper.properties")
    catalog = read("gradle/libs.versions.toml")
    ci = read(".github/workflows/android-ci.yml")
    build = read(".github/workflows/build-apk.yml")
    palette = read("app/src/main/java/com/inshirah/app/core/designsystem/BrandPalette.kt")
    manifest = read("app/src/main/AndroidManifest.xml")
    migration = read("app/src/main/java/com/inshirah/app/data/migration/LegacyStorageMigration.kt")
    cipher = read("app/src/main/java/com/inshirah/app/core/security/AndroidKeystoreVaultCipher.kt")
    settings_repo = read("app/src/main/java/com/inshirah/app/data/preferences/SettingsRepository.kt")
    db = read("app/src/main/java/com/inshirah/app/data/local/InshirahDatabase.kt")
    prayer_calc = read("app/src/main/java/com/inshirah/app/domain/prayer/PrayerCalc.kt")
    prayer_models = read("app/src/main/java/com/inshirah/app/domain/prayer/PrayerModels.kt")
    prayer_screen = read("app/src/main/java/com/inshirah/app/features/prayer/PrayerScreen.kt")
    location = read("app/src/main/java/com/inshirah/app/core/location/CurrentLocationProvider.kt")
    alarm_source = read("app/src/main/java/com/inshirah/app/notifications/Alarms.kt")
    schedule_source = read("app/src/main/java/com/inshirah/app/domain/schedule/Schedule.kt")
    reminder_ui = read("app/src/main/java/com/inshirah/app/features/prayer/NotificationSettingsCard.kt")
    main_app_ui = read("app/src/main/java/com/inshirah/app/app/InshirahApp.kt")
    quran_screen = read("app/src/main/java/com/inshirah/app/features/quran/QuranScreen.kt")
    quran_loader = read("app/src/main/java/com/inshirah/app/data/quran/QuranAssetLoader.kt")
    quran_search = read("app/src/main/java/com/inshirah/app/domain/quran/QuranSearch.kt")
    assistant = read("app/src/main/java/com/inshirah/app/features/search/AssistantScreen.kt")
    prayer_query = read("app/src/main/java/com/inshirah/app/domain/search/PrayerQueryParser.kt")
    quran_fetch = read("scripts/fetch_quran.py")
    quran_verify = read("scripts/verify_quran_asset.py")
    quran_audio_library = read("app/src/main/java/com/inshirah/app/features/quran/QuranAudioLibrary.kt")
    quran_audio_repository = read("app/src/main/java/com/inshirah/app/data/quran/audio/QuranAudioRepository.kt")
    quran_playback_service = read("app/src/main/java/com/inshirah/app/features/quran/playback/QuranPlaybackService.kt")
    quran_media_controller = read("app/src/main/java/com/inshirah/app/features/quran/playback/QuranMediaController.kt")

    require('namespace = "com.inshirah.app"' in app, "Android namespace changed unexpectedly")
    require('applicationId = "com.inshirah.app"' in app, "Application ID changed unexpectedly")
    require(re.search(r"\bminSdk\s*=\s*26\b", app) is not None, "minSdk must remain 26")
    require("minorApiLevel = 2" in app and "release(37)" in app, "compileSdk must remain API 37.2")
    require(re.search(r"\btargetSdk\s*=\s*36\b", app) is not None, "targetSdk must remain 36")
    require('"armeabi-v7a"' in app and '"arm64-v8a"' in app, "ARM32 and ARM64 must both be enabled")
    require('"x86"' not in app and '"x86_64"' not in app, "Intel ABIs are not part of target policy")
    require("appVersionName=0.9.4" in props and "appVersionCode=19" in props,
            "The current development release must be v0.9.4 / version code 18")
    require('agp = "9.4.1"' in catalog and 'kotlin = "2.5.0"' in catalog,
            "Pinned AGP/Kotlin toolchain changed unexpectedly")
    require('room = "2.8.5"' in catalog and 'datastore = "1.3.0"' in catalog and 'ksp = "2.3.15"' in catalog,
            "Room/DataStore/KSP versions do not match the reviewed stable toolchain")
    require('adhan = "0.0.7"' in catalog and 'com.batoulapps.adhan' in catalog,
            "Adhan Kotlin 0.0.7 must be pinned")
    require('media3 = "1.11.1"' in catalog and 'androidx-media3-exoplayer' in catalog and 'androidx-media3-session' in catalog,
            "Media3 must remain version-pinned in the version catalog")
    require("implementation(libs.adhan.kotlin)" in app, "Adhan Kotlin dependency is missing")
    require('id="UnsafeOptInUsageError"' in lint_config and 'name="opt-in" value="androidx.media3.common.util.UnstableApi"' in lint_config,
            "Android Lint must recognize the Media3 UnstableApi opt-in project-wide")
    require("implementation(libs.androidx.media3.exoplayer)" in app and "implementation(libs.androidx.media3.session)" in app,
            "Media3 ExoPlayer and Session dependencies are required for offline background playback")

    distribution = re.search(r"^distributionUrl=.*gradle-([0-9.]+)-bin\.zip$", wrapper, re.MULTILINE)
    require(distribution is not None and distribution.group(1) == "9.8.1", "Gradle Wrapper must use 9.8.1")
    require(re.search(r"^distributionSha256Sum=[0-9a-f]{64}$", wrapper, re.MULTILINE) is not None,
            "Gradle distribution SHA-256 must be configured")
    for name, workflow in (("Android CI", ci), ("Build APK", build)):
        require("run: bash scripts/ensure-gradle-wrapper.sh" in workflow,
                f"{name} must invoke wrapper bootstrap through bash")
        require('platforms;android-37.2' in workflow, f"{name} must install compile SDK 37.2")
        require("python3 scripts/fetch_quran.py" in workflow and "python3 scripts/verify_quran_asset.py" in workflow,
                f"{name} must prepare and verify the offline Quran asset before Gradle")

    require('android:allowBackup="false"' in manifest, "Local app data backup must remain disabled")
    require('android:name=".InshirahApplication"' in manifest, "Application startup migration must be registered")
    require('android.permission.ACCESS_COARSE_LOCATION' in manifest and 'android.permission.ACCESS_FINE_LOCATION' in manifest,
            "Coarse and fine location permissions should be declared")
    require('android.permission.POST_NOTIFICATIONS' in manifest and 'android.permission.SCHEDULE_EXACT_ALARM' in manifest,
            "Notification and exact-alarm permissions must be declared")
    require('android.permission.INTERNET' in manifest,
            "Explicit reader catalogue lookup and audio download need the normal Internet permission")
    require('android.permission.FOREGROUND_SERVICE' in manifest and
            'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK' in manifest and
            'android.permission.WAKE_LOCK' in manifest,
            "Media playback foreground-service and wake-lock permissions are required")
    require('android:name=".features.quran.playback.QuranPlaybackService"' in manifest and
            'androidx.media3.session.MediaSessionService' in manifest and
            'android:foregroundServiceType="mediaPlayback"' in manifest,
            "The Media3 playback service must be declared as a media-playback foreground service")
    for system_action in ('android.intent.action.BOOT_COMPLETED', 'android.intent.action.MY_PACKAGE_REPLACED',
                          'android.intent.action.TIME_SET', 'android.intent.action.TIMEZONE_CHANGED',
                          'android.intent.action.DATE_CHANGED',
                          'android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED'):
        require(system_action in manifest, f"Reminder rescheduling receiver is missing {system_action}")

    # The former private area is gone from navigation and screens. Its old encrypted vault is retained
    # only as a migration-compatibility safeguard, so updating does not silently destroy user data.
    require('AppDestination("القرآن"' in main_app_ui and 'QuranScreen(modifier)' in main_app_ui,
            "Quran must replace the former personal section in the primary navigation")
    require('QURAN_BOOKMARKS' in main_app_ui and 'bookmarksOnly = true' in main_app_ui,
            "Quran verse bookmarks must be reachable from the side drawer")
    require('features.personal' not in main_app_ui and 'PersonalScreen' not in main_app_ui and 'AppDestination("لكِ"' not in main_app_ui,
            "The removed personal section must not remain in application navigation")
    require('encryptedPayload = AndroidKeystoreVaultCipher().encrypt' in migration,
            "Legacy private records must remain encrypted during one-time migration")
    require('KeyProperties.BLOCK_MODE_GCM' in cipher and 'KeyProperties.KEY_ALGORITHM_AES' in cipher,
            "Legacy encrypted archive must continue to use AES-GCM with Android Keystore")
    require('database.withTransaction' in migration and 'insertMigrationMarker' in migration,
            "Legacy migration must be transactional and idempotent")
    require('SharedPreferencesMigration' in settings_repo and 'setOf("lat", "lon", "method")' in settings_repo,
            "Only legacy prayer settings should migrate automatically into DataStore")

    for setting_key in ('PRAYER_REMINDERS_ENABLED', 'FAJR_REMINDER_ENABLED', 'DHUHR_REMINDER_ENABLED',
                        'ASR_REMINDER_ENABLED', 'MAGHRIB_REMINDER_ENABLED', 'ISHA_REMINDER_ENABLED',
                        'ADHKAR_REMINDERS_ENABLED', 'MORNING_ADHKAR_REMINDER_ENABLED',
                        'EVENING_ADHKAR_REMINDER_ENABLED', 'SLEEP_ADHKAR_REMINDER_ENABLED',
                        'NOTIFICATION_SOUND_ENABLED', 'NOTIFICATION_VIBRATION_ENABLED'):
        require(setting_key in settings_repo, f"Persistent reminder setting is missing: {setting_key}")
    require('fun remindersFor(' in schedule_source and 'fun nextReminder(' in schedule_source and 'Kind.SUNRISE -> false' in schedule_source,
            "Only enabled prayer/adhkar reminders should be scheduled; sunrise must remain timetable-only")
    require('fun nextPrayer(' in schedule_source and 'fun nextPrayerNamed(' in schedule_source and 'fun prayerTimetable(' in schedule_source,
            "Search must be able to resolve actual prayer times without confusing sunrise or adhkar")
    require('Schedule.nextReminder(settings)' in alarm_source and 'Schedule.isReminderEnabled(kind, name, settings)' in alarm_source,
            "Alarm scheduler must honor current reminder preferences, including stale queued alarms")
    require('setExactAndAllowWhileIdle' in alarm_source and 'setAndAllowWhileIdle' in alarm_source and 'canScheduleExactAlarms' in alarm_source,
            "Exact alarms need a permission-aware inexact fallback")
    require('NotificationChannel' in alarm_source and 'R.raw.inshirah_chime' in alarm_source and
            'R.raw.tap_done' in alarm_source and 'prayer_adhan' in alarm_source and
            'adhkar_notice' in alarm_source and 'enableVibration(true)' in alarm_source,
            "Prayer and adhkar must use separate fixed-default sound/vibration channels")
    require('notificationSoundEnabled' not in reminder_ui and 'notificationVibrationEnabled' not in reminder_ui and
            'تخصيص نغمة وقنوات إنشراح' not in reminder_ui,
            "Notification sound/vibration controls must not be exposed in app settings")
    require('rememberLauncherForActivityResult' in reminder_ui and 'POST_NOTIFICATIONS' in reminder_ui,
            "Android 13 notification permission must be requested from notification settings")
    require('ACTION_REQUEST_SCHEDULE_EXACT_ALARM' in reminder_ui,
            "Android 12+ exact-alarm special access needs an in-app settings shortcut")
    require('startup_permissions_requested' in main_app_ui and 'ACCESS_COARSE_LOCATION' in main_app_ui and
            'POST_NOTIFICATIONS' in main_app_ui and 'launcher.launch(requested.toTypedArray())' in main_app_ui,
            "First launch must request location and Android 13+ notification access through OS dialogs")
    require('ACTION_REQUEST_SCHEDULE_EXACT_ALARM' in main_app_ui and 'exact_alarm_prompt_checked' in main_app_ui and
            'حتى يصلك الأذان في وقته' in main_app_ui and 'Alarms.scheduleNext(context)' in main_app_ui,
            "First launch/update must explain exact-alarm access and reschedule on return from system settings")

    require('version = 2' in db and 'Migration(1, 2)' in db and '.addMigrations(MIGRATION_1_2)' in db,
            "Room database must retain the explicit v1→v2 migration")
    require('`adhkar_favorites`' in db and '`tasbih_counters`' in db,
            "Room v2 must keep favorites and Tasbih tables")
    room_migration_check = read("scripts/verify_room_v2_migration.py")
    require('sqlite3.connect(":memory:")' in room_migration_check and 'personal_vault' in room_migration_check,
            "Room migration smoke test must verify old encrypted records remain preserved")
    dao = read("app/src/main/java/com/inshirah/app/data/local/InshirahDao.kt")
    adhkar_repo = read("app/src/main/java/com/inshirah/app/data/repository/AdhkarProgressRepository.kt")
    favorites_repo = read("app/src/main/java/com/inshirah/app/data/repository/AdhkarFavoritesRepository.kt")
    tasbih_repo = read("app/src/main/java/com/inshirah/app/data/repository/TasbihCounterRepository.kt")
    tasbih_rules = read("app/src/main/java/com/inshirah/app/domain/tasbih/TasbihCounterRules.kt")
    adhkar_data = read("app/src/main/java/com/inshirah/app/data/content/AdhkarData.kt")
    adhkar_screen = read("app/src/main/java/com/inshirah/app/features/adhkar/AdhkarScreen.kt")
    require('observeAdhkarHistory' in dao and 'observeHistory' in adhkar_repo,
            "Daily adhkar history must be queryable")
    require('deleteOldAdhkarProgress' not in dao and 'pruneOtherDays' not in adhkar_repo and 'pruneOtherDays' not in adhkar_screen,
            "Daily adhkar history must not be purged when a new day starts")
    require('AdhkarFavoriteEntity' in favorites_repo and 'observeIds' in favorites_repo,
            "Adhkar favorites must be persisted locally")
    require('insertTasbihCounter' in dao and 'incrementTasbihCounter' in dao and 'deleteCustomTasbihCounter' in dao,
            "Tasbih counters must support persistent create/increment/delete operations")
    require('TasbihCounterRules' in tasbih_repo and 'MAX_TARGET' in tasbih_rules,
            "Tasbih counter inputs must be validated")
    require('source:' in adhkar_data and 'sourceUrl:' in adhkar_data and 'المصدر' in adhkar_screen,
            "Dhikr entries must expose their source references")

    require('AdhanPrayerTimes' in prayer_calc and 'calculated.fajr.toEpochMilliseconds()' in prayer_calc,
            "Prayer engine must preserve Adhan UTC epoch instants")
    require('AdhanQibla' in prayer_calc, "Qibla bearing must use Adhan's validated calculation")
    require('HighLatitudePolicy' in prayer_models and 'Madhab' in prayer_models,
            "Madhab and high-latitude options must be modeled")
    require('locationConfigured = hasValidLocation' in settings_repo,
            "Missing coordinates must not silently default to Makkah")
    require('getCurrentLocation' in location and 'requestSingleUpdate' in location,
            "Fresh single-location acquisition must support API 26+")
    require('Sensor.TYPE_ROTATION_VECTOR' in prayer_screen and 'Sensor.TYPE_MAGNETIC_FIELD' in prayer_screen and 'GeomagneticField' in prayer_screen,
            "Live Qibla compass needs rotation-vector and fallback sensors")
    require('unregisterListener(listener)' in prayer_screen, "Compass listeners must be released when the screen leaves composition")
    require('Lifecycle.Event.ON_PAUSE' in prayer_screen and 'Lifecycle.State.RESUMED' in prayer_screen,
            "Compass sensors must not continue running while the app is backgrounded")

    # Quran is part of the installed app, while network access is used only by the source-build script.
    require('QuranAssetLoader.load(context)' in quran_screen and 'QuranSearch.search' in quran_screen,
            "Quran reader must load the local Quran asset and support verse search")
    require('EXPECTED_SURAH_COUNT = 114' in quran_loader and 'EXPECTED_AYAH_COUNT = 6236' in quran_loader and
            'expectedAyahCounts' in quran_loader and 'EXPECTED_AYAH_COUNTS' in quran_fetch and
            'EXPECTED_AYAH_COUNTS' in quran_verify and 'madani-604' in quran_fetch and
            'previousMushafPage' in quran_loader and 'pageNumbers' in quran_screen,
            "Quran asset loader and build scripts must validate complete text counts and 604-page mapping")
    require('audio is never streamed' in quran_audio_repository and 'filesDir' in quran_audio_repository and
            'URL(url)' in quran_audio_repository and 'MediaItem.Builder()' in quran_screen and
            'Uri.fromFile(file)' in quran_screen and 'track.url' not in quran_screen,
            "Quran audio must be downloaded on demand and played only from app-private local files")
    require('aymn' not in quran_audio_repository.lower() or 'أيمن رشدي سويد' in quran_audio_repository,
            "The first default reciter must remain Ayman Rushdy Swaid")
    for reader_name in ('أيمن رشدي سويد', 'الزين محمد أحمد', 'عبدالرحمن السديس'):
        require(reader_name in quran_audio_repository, f"Default reciter missing: {reader_name}")
    app_entry = read("app/src/main/java/com/inshirah/app/app/InshirahApp.kt")
    require("@UnstableApi\n@Composable\nfun InshirahApp()" in app_entry,
            "The app navigation entry point must propagate Media3 UnstableApi to QuranScreen call sites")
    require('@UnstableApi\n@Composable\ninternal fun rememberQuranMediaController' in quran_media_controller,
            "Media3 UnstableApi must annotate the controller declaration directly for Android Lint")
    require('@UnstableApi\n@Composable\nfun QuranScreen' in quran_screen and
            '@UnstableApi\n@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)\n@Composable\nprivate fun QuranReader' in quran_screen and
            '@UnstableApi\n@Composable\nprivate fun QuranPlaybackBar' in quran_screen,
            "Media3 UnstableApi must annotate each Media3-using Quran composable directly")
    require('@OptIn(UnstableApi::class)' not in quran_screen and
            '@OptIn(UnstableApi::class)' not in quran_media_controller and
            'UnstableApi::class' not in quran_screen,
            "Do not use Kotlin @OptIn with Media3 UnstableApi; it is not a Kotlin RequiresOptIn annotation")
    require('QuranPlaybackService' in quran_media_controller and 'MediaController.Builder' in quran_media_controller and
            'setMediaButtonPreferences' in quran_playback_service and 'COMMAND_STOP' in quran_playback_service and
            'onTaskRemoved' in quran_playback_service,
            "Background playback must expose system controls and stop cleanly when playback ends")
    require('اكتشاف قراء إضافيين' in quran_audio_library and 'ابدأ التنزيل' in quran_audio_library and
            'repository.download(pack)' in quran_audio_library,
            "Additional reciters must be searched/downloaded only through explicit UI actions")
    require('fun search(' in quran_search and 'fun find(' in quran_search,
            "Quran search must support local verse retrieval and bookmark resolution")
    require('toggleBookmark' in quran_screen and 'putStringSet' in quran_screen and 'putInt("surah"' in quran_screen,
            "Quran bookmarks and reading progress must persist locally")
    require('QuranSearch.search' in assistant and 'SmartSearch.search' in assistant and 'PrayerQueryParser.parse' in assistant,
            "Local assistant must search Quran, adhkar, and prayer queries")
    require('Tanzil.net' in read("docs/QURAN_TEXT.md") and
            'License: Creative Commons Attribution 3.0' in quran_fetch and
            'CHANGING IT IS NOT ALLOWED' in quran_fetch and
            'https://api.alquran.cloud/v1/quran/quran-simple' in quran_fetch and
            'tanzil.net' in quran_screen and 'openTanzilSource' in quran_screen and
            '6236' in quran_verify,
            "Quran source, complete Tanzil terms, live source link, and completeness checks must be documented")

    prayer_tests = read("app/src/test/java/com/inshirah/app/domain/prayer/PrayerCalcTest.kt")
    require('ZoneId.of("America/New_York")' in prayer_tests and 'zoneId =' not in prayer_tests,
            "Prayer calculation tests must format UTC instants in the test zone without passing a removed adapter argument")
    source_root = ROOT / "app/src/main/java"
    source_text = "\n".join(path.read_text(encoding="utf-8") for path in source_root.rglob("*.kt"))
    require("class Prefs(" not in source_text and "Prefs(context)" not in source_text,
            "Production code must not use the removed synchronous Prefs wrapper")
    require(source_text.count('getSharedPreferences("inshirah"') == 0,
            "Legacy SharedPreferences access must remain isolated to the migration boundary")

    for token in ("0xFF636363", "0xFF000000", "0xFFA576AD", "0xFFFF7BE1"):
        require(token in palette, f"Approved brand palette token missing: {token}")

    print("Inshirah policy check passed: v0.9.4; offline-only Quran audio downloads/playback; Media3 background session; Madani 604-page Mushaf; first-launch permissions; fixed reminder channels; Quran search/bookmarks; legacy personal data preserved; Adhan prayer engine; live Qibla; minSdk 26; ARM32+ARM64; approved 60/30/10 palette")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"PROJECT POLICY CHECK FAILED: {exc}", file=sys.stderr)
        raise SystemExit(1)
