#!/usr/bin/env python3
"""Validate Inshirah v0.7.0 build, compatibility, privacy, prayer, adhkar, and reminder policy."""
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
    props = read("gradle.properties")
    wrapper = read("gradle/wrapper/gradle-wrapper.properties")
    catalog = read("gradle/libs.versions.toml")
    ci = read(".github/workflows/android-ci.yml")
    build = read(".github/workflows/build-apk.yml")
    bootstrap = read("scripts/ensure-gradle-wrapper.sh")
    room_migration_check = read("scripts/verify_room_v2_migration.py")
    palette = read("app/src/main/java/com/inshirah/app/core/designsystem/BrandPalette.kt")
    manifest = read("app/src/main/AndroidManifest.xml")
    migration = read("app/src/main/java/com/inshirah/app/data/migration/LegacyStorageMigration.kt")
    cipher = read("app/src/main/java/com/inshirah/app/core/security/AndroidKeystoreVaultCipher.kt")
    personal_repo = read("app/src/main/java/com/inshirah/app/data/repository/PersonalRepository.kt")
    pin_repo = read("app/src/main/java/com/inshirah/app/data/security/PersonalLockRepository.kt")
    pin_rules = read("app/src/main/java/com/inshirah/app/domain/personal/PersonalPinRules.kt")
    personal_records = read("app/src/main/java/com/inshirah/app/domain/personal/PersonalRecords.kt")
    personal_tracking_rules = read("app/src/main/java/com/inshirah/app/domain/personal/PersonalTrackingRules.kt")
    personal_screen = read("app/src/main/java/com/inshirah/app/features/personal/PersonalScreen.kt")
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

    require('namespace = "com.inshirah.app"' in app, "Android namespace changed unexpectedly")
    require('applicationId = "com.inshirah.app"' in app, "Application ID changed unexpectedly")
    require(re.search(r"\bminSdk\s*=\s*26\b", app) is not None, "minSdk must remain 26")
    require("minorApiLevel = 2" in app and "release(37)" in app, "compileSdk must remain API 37.2")
    require(re.search(r"\btargetSdk\s*=\s*36\b", app) is not None, "targetSdk must remain 36")
    require('"armeabi-v7a"' in app and '"arm64-v8a"' in app, "ARM32 and ARM64 must both be enabled")
    require('"x86"' not in app and '"x86_64"' not in app, "Intel ABIs are not part of target policy")

    require("appVersionName=0.7.0" in props and "appVersionCode=11" in props,
            "The current release must be v0.7.0 / version code 11")
    require('agp = "9.4.1"' in catalog and 'kotlin = "2.5.0"' in catalog,
            "Pinned AGP/Kotlin toolchain changed unexpectedly")
    require('room = "2.8.5"' in catalog and 'datastore = "1.3.0"' in catalog and 'ksp = "2.3.15"' in catalog,
            "Room/DataStore/KSP versions do not match the reviewed stable toolchain")
    require('adhan = "0.0.7"' in catalog and 'com.batoulapps.adhan' in catalog,
            "Adhan Kotlin 0.0.7 must be pinned")
    require("implementation(libs.adhan.kotlin)" in app, "Adhan Kotlin dependency is missing")

    distribution = re.search(r"^distributionUrl=.*gradle-([0-9.]+)-bin\.zip$", wrapper, re.MULTILINE)
    require(distribution is not None and distribution.group(1) == "9.8.1", "Gradle Wrapper must use 9.8.1")
    require(re.search(r"^distributionSha256Sum=[0-9a-f]{64}$", wrapper, re.MULTILINE) is not None,
            "Gradle distribution SHA-256 must be configured")
    for name, workflow in (("Android CI", ci), ("Build APK", build)):
        require("run: bash scripts/ensure-gradle-wrapper.sh" in workflow,
                f"{name} must invoke wrapper bootstrap through bash")
        require('platforms;android-37.2' in workflow, f"{name} must install compile SDK 37.2")

    require('android:allowBackup="false"' in manifest, "Sensitive local data backup must remain disabled")
    require('android:name=".InshirahApplication"' in manifest, "Application startup migration must be registered")
    require('android.permission.ACCESS_COARSE_LOCATION' in manifest and 'android.permission.ACCESS_FINE_LOCATION' in manifest,
            "Coarse and fine location permissions should be declared")
    require('android.permission.POST_NOTIFICATIONS' in manifest and 'android.permission.SCHEDULE_EXACT_ALARM' in manifest,
            "Notification and exact-alarm permissions must be declared")
    for system_action in ('android.intent.action.BOOT_COMPLETED', 'android.intent.action.MY_PACKAGE_REPLACED',
                          'android.intent.action.TIME_SET', 'android.intent.action.TIMEZONE_CHANGED',
                          'android.intent.action.DATE_CHANGED',
                          'android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED'):
        require(system_action in manifest, f"Reminder rescheduling receiver is missing {system_action}")
    require('KeyProperties.BLOCK_MODE_GCM' in cipher and 'KeyProperties.KEY_ALGORITHM_AES' in cipher,
            "Personal vault must use AES-GCM with Android Keystore")
    require('PersonalRecordsCodec.decode(cipher.decrypt' in personal_repo,
            "Personal records must be decrypted only through the vault cipher")
    require('FORMAT_VERSION = 2' in personal_records and 'format == LEGACY_FORMAT_VERSION || format == FORMAT_VERSION' in personal_records,
            "Personal vault codec must add qada history and retain v1 payload compatibility")
    require('QadaEntry' in personal_records and 'qadaHistory' in personal_tracking_rules,
            "Qada balance changes must be retained in the encrypted history")
    require('addCompletedPeriod' in personal_repo and 'updatePeriod' in personal_repo and 'deletePeriod' in personal_repo,
            "Personal period records must support dated entry, editing, and deletion")
    require('PeriodTimelineRules.sortAndValidate' in personal_repo and 'overlap' in personal_tracking_rules,
            "Period timeline changes must reject overlapping or invalid record sequences")
    require('QadaBalanceRules.applyAdjustment' in personal_repo and 'QadaEntry' in personal_tracking_rules,
            "Qada balance changes must be bounded and audit-logged")
    require('qada history entry cannot be in the future' in personal_repo,
            "Qada changes must not be written with future audit dates")
    require('cycleEstimate()' in personal_records and 'MIN_ESTIMATE_INTERVALS' in personal_records,
            "Cycle predictions must require sufficient actual history")
    require('PersonalPinRules.normalize' in pin_repo and 'lockoutDelayMillis' in pin_rules,
            "Personal PIN must validate digits and enforce a progressive lockout")
    require('A PIN is already configured' in pin_repo and 'verifyPinLocked(currentPin)' in pin_repo,
            "An existing PIN must not be replaced or disabled without verifying the current PIN")
    require('nextFailureCount' in pin_repo and 'MAX_TRACKED_FAILURES' in pin_rules,
            "PIN retry counters must be bounded even if stored settings are corrupted")
    require('AndroidKeyStore' in pin_repo and 'HmacSHA256' in pin_repo,
            "Personal PIN verifier must use a non-exportable Android Keystore HMAC key")
    require('Lifecycle.Event.ON_STOP' in personal_screen and 'PersonalUnlockPanel' in personal_screen,
            "Personal area must relock after backgrounding and require PIN when enabled")
    require('import androidx.compose.runtime.LaunchedEffect' in personal_screen,
            "PIN lockout countdown must have its Compose effect import")
    require('findComponentActivity()' in personal_screen and 'ContextWrapper' in personal_screen,
            "Personal screen must find the host activity through wrapped Compose contexts")
    home_screen = read("app/src/main/java/com/inshirah/app/features/home/HomeScreen.kt")
    require('PersonalRepository' not in home_screen and 'periodActive' not in home_screen,
            "Home must not disclose menstrual tracking status outside the private section")
    require('encryptedPayload = AndroidKeystoreVaultCipher().encrypt' in migration,
            "Legacy personal data must be encrypted before insertion into Room")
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
    require('Schedule.nextReminder(settings)' in alarm_source and 'Schedule.isReminderEnabled(kind, name, settings)' in alarm_source,
            "Alarm scheduler must honor current reminder preferences, including stale queued alarms")
    require('setExactAndAllowWhileIdle' in alarm_source and 'setAndAllowWhileIdle' in alarm_source and 'canScheduleExactAlarms' in alarm_source,
            "Exact alarms need a permission-aware inexact fallback")
    require('NotificationChannel' in alarm_source and 'RingtoneManager.getDefaultUri' in alarm_source and 'enableVibration' in alarm_source,
            "Prayer/adhkar notification channels must honor sound and vibration preferences")
    require('rememberLauncherForActivityResult' in reminder_ui and 'POST_NOTIFICATIONS' in reminder_ui,
            "Android 13 notification permission must be requested from notification settings")
    require('ACTION_REQUEST_SCHEDULE_EXACT_ALARM' in reminder_ui,
            "Android 12+ exact-alarm special access needs an in-app settings shortcut")
    require('notificationPermission.launch' not in main_app_ui,
            "Notification access must not be requested automatically on first launch")
    require('PersonalRepository' not in alarm_source and 'isPeriodActive' not in alarm_source,
            "Prayer reminder delivery must not infer religious rulings from private cycle records")
    require('database.withTransaction' in migration and 'insertMigrationMarker' in migration,
            "Legacy migration must be transactional and idempotent")
    require('legacyPersonal.edit().remove("qada").remove("periods").commit()' in migration,
            "Legacy personal keys must be removed only after successful migration commit")
    require('exportSchema = true' in db and 'room.schemaLocation' in app,
            "Room schema export must be enabled")
    require('version = 2' in db and 'Migration(1, 2)' in db and '.addMigrations(MIGRATION_1_2)' in db,
            "Room database must use the explicit v1→v2 migration")
    require('`adhkar_favorites`' in db and '`tasbih_counters`' in db,
            "Room v2 must add favorites and Tasbih tables")
    require('sqlite3.connect(":memory:")' in room_migration_check and 'personal_vault' in room_migration_check,
            "Room migration smoke test must verify preserved existing rows")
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
    prayer_tests = read("app/src/test/java/com/inshirah/app/domain/prayer/PrayerCalcTest.kt")
    require('ZoneId.of("America/New_York")' in prayer_tests and 'zoneId =' not in prayer_tests,
            "Prayer calculation tests must format UTC instants in the test zone without passing a removed adapter argument")

    source_root = ROOT / "app/src/main/java"
    source_text = "\n".join(p.read_text(encoding="utf-8") for p in source_root.rglob("*.kt"))
    require("class Prefs(" not in source_text and "Prefs(context)" not in source_text,
            "Production code must not use the removed synchronous Prefs wrapper")
    require(source_text.count('getSharedPreferences("inshirah"') == 0,
            "Legacy SharedPreferences access must remain isolated to the migration boundary")

    for token in ("0xFF636363", "0xFF000000", "0xFFA576AD", "0xFFFF7BE1"):
        require(token in palette, f"Brand palette token missing: {token}")

    print("Inshirah policy check passed: v0.7.0; Room v2; adhkar favorites/history; Tasbih; Adhan prayer engine; live Qibla; encrypted personal vault; cycle calendar and history; qada audit log; PIN privacy gate; per-event reminders; sound/vibration channels; exact-alarm fallback; time/timezone rescheduling; minSdk 26; ARM32+ARM64")
    return 0

if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except RuntimeError as exc:
        print(f"PROJECT POLICY CHECK FAILED: {exc}", file=sys.stderr)
        raise SystemExit(1)
