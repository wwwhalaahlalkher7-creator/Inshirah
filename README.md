# إنشراح — Inshirah

**Version 0.1.1 — Foundation and build pipeline**

إنشراح تطبيق Android أصلي قيد التطوير، يجمع مواقيت الصلاة والقبلة والأذكار والمتابعة الشخصية والبحث المحلي. فلسفة المشروع هي العمل دون إنترنت للوظائف الأساسية، وتقليل الاعتماديات، واحترام خصوصية المستخدم.

## التقنية والتوافق

- Kotlin + Jetpack Compose.
- Android 8.0 (API 26) كحد أدنى.
- `compileSdk = 37.0` و`targetSdk = 36` (Android 17 API 37.0).
- سياسة المعماريات للمكتبات الأصلية: ARM32 (`armeabi-v7a`) وARM64 (`arm64-v8a`) فقط.
- لا يوجد Backend أو API مدفوع مطلوب للوظائف الأساسية.
- إصدار التطوير الحالي: `0.1.1`، ورمز الإصدار `2`.

## البناء

راجع [`docs/BUILDING.md`](docs/BUILDING.md) لمعرفة نسخ الأدوات وأوامر البناء وطريقة استخدام GitHub Actions.

- `Android CI`: فحص سياسة المشروع، واختبارات الوحدة، وAndroid Lint، وبناء Debug.
- `Build Inshirah APK`: تشغيل يدوي لبناء APK تجريبي ورفعه كـ Artifact.

**ملاحظة حول Gradle Wrapper:** الأرشيف الأصلي لم يتضمن ملفات Gradle Wrapper. لذلك ينشئ GitHub Actions الـ Wrapper الرسمي باستخدام Gradle 9.9.4 في بداية كل تشغيل، ويتحقق من بصمة ملف JAR. يُستدعى سكربت التهيئة عبر `bash` حتى لا يعتمد CI على صلاحية التنفيذ (executable bit) التي قد تضيع عند رفع الملفات أو استخراج ZIP، ثم يُبنى المشروع عبر `./gradlew`. تُرفع الملفات الناتجة أيضاً كـ Artifact باسم `inshirah-gradle-wrapper` لاستخدامها محلياً اختيارياً. إضافة هذه الملفات إلى المستودع موصى بها للبناء المحلي، لكنها ليست شرطاً لتشغيل GitHub Actions في المرات التالية.

## ملاحظة Android 17 SDK

تُثبّت منصة Android 17 في SDK Manager باسم الحزمة `platforms;android-37.0`، وليس `platforms;android-37`. ويحدد Gradle `minorApiLevel = 0` صراحةً حتى يطابق إعداد البناء اسم المنصة المثبتة.

## الحالة الحالية

- `scripts/verify_project.py` يمنع الانحراف غير المقصود عن إصدار التطبيق، وحد Android الأدنى، والمعماريات، وإصدارات أدوات البناء.

هذا إصدار تأسيسي. تمت إضافة تجهيزات البناء والاختبارات الأولية، لكن لا يمكن وصف التطبيق بأنه جاهز للنشر قبل نجاح GitHub Actions وتشغيل اختبارات على أجهزة Android فعلية.

## المراجع

- المشاريع المرجعية وتوصيات التراخيص: [`docs/OPEN_SOURCE_REFERENCES.md`](docs/OPEN_SOURCE_REFERENCES.md).
- سجل التغييرات: [`CHANGELOG.md`](CHANGELOG.md).
