# إنشراح — Inshirah

**Version 0.1.1 — Foundation and build pipeline**

إنشراح تطبيق Android أصلي قيد التطوير، يجمع مواقيت الصلاة والقبلة والأذكار والمتابعة الشخصية والبحث المحلي. فلسفة المشروع هي العمل دون إنترنت للوظائف الأساسية، وتقليل الاعتماديات، واحترام خصوصية المستخدم.

## التقنية والتوافق

- Kotlin + Jetpack Compose.
- Android 8.0 (API 26) كحد أدنى.
- `compileSdk = 37` و`targetSdk = 36`.
- سياسة المعماريات للمكتبات الأصلية: ARM32 (`armeabi-v7a`) وARM64 (`arm64-v8a`) فقط.
- لا يوجد Backend أو API مدفوع مطلوب للوظائف الأساسية.
- إصدار التطوير الحالي: `0.1.1`، ورمز الإصدار `2`.

## البناء

راجع [`docs/BUILDING.md`](docs/BUILDING.md) لمعرفة نسخ الأدوات وأوامر البناء وطريقة استخدام GitHub Actions.

- `Android CI`: اختبارات الوحدة وAndroid Lint.
- `Build Inshirah APK`: تشغيل يدوي لبناء APK تجريبي ورفعه كـ Artifact.

**ملاحظة حول Gradle Wrapper:** الأرشيف الأصلي لم يتضمن ملفات Gradle Wrapper. لذلك يقوم أول تشغيل لـ GitHub Actions بإنشاء الـ Wrapper باستخدام Gradle 9.9.4 ثم يرفع ملفاته كـ Artifact باسم `inshirah-gradle-wrapper`. نزّل هذا الـ Artifact وأضف الملفات إلى المستودع حتى يصبح البناء المحلي موحداً.

## الحالة الحالية

هذا إصدار تأسيسي. تمت إضافة تجهيزات البناء والاختبارات الأولية، لكن لا يمكن وصف التطبيق بأنه جاهز للنشر قبل نجاح GitHub Actions وتشغيل اختبارات على أجهزة Android فعلية.

## المراجع

- المشاريع المرجعية وتوصيات التراخيص: [`docs/OPEN_SOURCE_REFERENCES.md`](docs/OPEN_SOURCE_REFERENCES.md).
- سجل التغييرات: [`CHANGELOG.md`](CHANGELOG.md).
