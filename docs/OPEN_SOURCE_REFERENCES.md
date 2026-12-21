# المشاريع المفتوحة المرجعية — توصيات الاستخدام

هذه المشاريع وجدناها في بحث GitHub عند التخطيط لـ«إنشراح». كود «إنشراح» الحالي **مكتوب من الصفر** ولم يُنسخ منها، وإنما استلهمنا الأفكار والبنية.
المعلومات هنا مأخوذة من صفحات المشاريع (README) ولم نفحص جودة الكودات فحصاً معمّقاً.

## القاعدة الذهبية للتراخيص

- **GPL-3.0 / GPL-3.0-or-later:** نسخ أي كود منها داخل «إنشراح» يلزم التطبيق كله بنفس الرخصة (فتح المصدر). قراءة الكود لفهم البنية ثم إعادة الكتابة لا يلزم.
- راجع ملف `LICENSE` في كل مشروع قبل النسخ. لم نتحقق من رخصة كل مشروع بالتفصيل.
- **Khushu:** الكود مفتوح لكن اسمه وشعاره وأصوله البصرية محمية. لا تستخدمها.
- للشفافية: اذكر المشاريع التي تنسخ منها في شاشة «عن التطبيق».

## 1) مواقيت الصلاة والتنبيهات

| المشروع | التوصية | ما يفيدنا |
|---|---|---|
| [PrayFirst](https://github.com/mhss1/PrayFirst) | **مرجع بنية (موصى به)** | Kotlin + Compose + Room + WorkManager + AlarmManager، نفس مسارنا. الرخصة GPL-3.0. |
| [Khushu](https://github.com/greykaizen/khushu) | مرجع أفكار فقط | تتبع الصلاة، ويدجت الشاشة، تسابيح، قرآن. العلامة محمية. |
| [Adhani](https://github.com/ki1lux/Adhani) | مرجع فكرة | تخزين شهر كامل لتعمل المواقيت بلا إنترنت. يعتمد على Aladhan API، ونحن نفضّل الحساب المحلي. |
| [Prayers-Times](https://github.com/mahmmedn19/Prayers-Times) | اختياري | مواقيت واتجاه القبلة مع طرق حساب متعددة. يعتمد على Retrofit (شبكة). |

**قرار v0.4.0:** استبدلنا الحساب التقريبي الأولي بمحرك Adhan Kotlin المحلي؛ تُستخدم مكتبته من خلال طبقة تكييف صغيرة داخل `PrayerCalc.kt`.

## 2) الأذكار

| المشروع | التوصية | ما يفيدنا |
|---|---|---|
| [Wazaker](https://github.com/hamza94max/Wazaker) | **مرجع بنية** | أذكار صباح/مساء، عدّاد، قبلة، إشعارات، MVVM + Hilt + WorkManager. |
| [azqarApp](https://github.com/wdelawed/azqarApp) | مرجع فكرة | تنبيه دوري لكل ذكر يختاره المستخدم. |
| [Azkary](https://github.com/ahmdadl/azkary) | مرجع محتوى/واجهة | أذكار وأدعية وسبحة، مفتوح بـ GPL-3.0. |
| [Arkani](https://github.com/noursh26/arkani) | **غير موصى به** | يعتمد على خادم Laravel وإشعارات OneSignal، ويخالف هدف «بلا إنترنت». |

**تنبيه مهم:** نصوص الأذكار في `Data.kt` أولية. دقّقها من مصدر موثوق مثل «حصن المسلم» قبل النشر، ولا تعتمد على نسخها من مشروع آخر دون تدقيق.

## 3) متتبع الدورة (قسم البنات)

| المشروع | التوصية | ما يفيدنا |
|---|---|---|
| [Mooneva Cycle](https://f-droid.org/en/packages/com.mooneva.app/) | **مرجع ميزات وخصوصية (موصى به)** | بلا إنترنت، قفل PIN، وضع تمويه الأيقونة، تنبؤات وأعراض. GPL-3.0. |
| [Menstrudel](https://github.com/J-shw/Menstrudel) | مرجع أفكار | تخزين محلي SQLite، تذكير حبوب ومنتجات صحية (Flutter). |
| Oky (UNICEF) | مرجع تصميم | مفتوح المصدر، يتنبأ بالدورة بتعلّم آلي محلي، وتصميمه يخفي طبيعته عن المتلصص. |

**ميزتنا الفريدة:** ربط الدورة بتعليق تنبيهات الصلاة وعدّاد قضاء الصيام، ولم نجد هذا في المشاريع أعلاه.
**أولوية قادمة:** قفل PIN ووضع تمويه الأيقونة، مأخوذان من فكرة Mooneva.

## 4) الذكاء الاصطناعي بدون إنترنت

| المورد | التوصية | ملاحظة |
|---|---|---|
| [Google AI Edge Gallery / mediapipe-samples](https://github.com/google-ai-edge/mediapipe-samples) | مرجع تجارب | تطبيقات تجريبية لتشغيل النماذج على الجهاز. |
| [LLM Inference API](https://developers.google.com/edge/mediapipe/solutions/genai/llm_inference/android) | حذر | الواجهة في وضع الصيانة والبديل LiteRT-LM. يحتاج ملف نموذج وأجهزة قوية (يوصى بـ 4GB ذاكرة لـ Gemma 3 1B). |

**قرارنا:** بحث دلالي خفيف بلا ملف نموذج (`SmartSearch.kt`)، ثم نموذج embeddings صغير لاحقاً. لا نستخدم نموذجاً توليدياً للفتاوى لأن النماذج الصغيرة تهلوس.

## خلاصة التوصيات

1. للبنية: **PrayFirst** و**Wazaker** (Kotlin).
2. للخصوصية وقسم البنات: **Mooneva** و**Oky**.
3. للأذكار: دقّق النصوص من مصدر موثوق ولا تنسخها آلياً.
4. لا تنسخ كوداً GPL إلا إن قررت فتح مصدر «إنشراح».


## Integration actually used in v0.4.0

- **Adhan Kotlin**: `com.batoulapps.adhan:adhan2:0.0.7`, MIT, integrated as a dependency for offline prayer-time and Qibla calculations. Its upstream calculation presets and high-latitude logic are used through a small Inshirah adapter; no upstream app UI or GPL application source was copied. See `docs/THIRD_PARTY_NOTICES.md` and `licenses/ADHAN-KOTLIN-MIT.txt`.
