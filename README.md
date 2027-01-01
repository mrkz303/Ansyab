# Study Dashboard

تطبيق Android أصلي (Kotlin، بدون مكتبات خارجية، minSdk 31): مؤقت تركيز ومهام وPDF وقوائم يوتيوب وأصوات وودجتين.
الإصدار الحالي 5.1 (versionCode 31).

## الجديد في 5.1
- نافذة المهمة (جديدة / تعديل) صارت لوحة سفلية بألوان الثيم وخط Cairo مثل لوحة الإعدادات.
- اختيار ملف PDF للمهمة صار بنفس الشكل، مع المادة تحت كل ملف وإطار حول الملف المختار.

## البنية
- `app/src/main/java/com/study/dashboard/` كل الكود
- `app/src/main/res/` تخطيط الودجت (`layout/`) ومعلوماته (`xml/`) والأيقونات والأشكال (`drawable/`)
- `app/src/main/assets/` `lists.html` (واجهة القوائم) و`cairo.ttf`
- `app/src/main/AndroidManifest.xml` الشاشات والخدمات والأذونات
- `tools/` سكربت البناء ومفتاح التوقيع

## الملفات (كلها Kotlin)
| الملف | وظيفته |
|---|---|
| Timer | منطق الجولات والراحة (دوال صافية) |
| Store | الحفظ: المهام، المدد، الإحصاءات، الثيم. `look` = لون الفترة الحالية |
| Theme | `THEMES` و`BREAK` (لون الراحة) |
| MainActivity | شاشة المؤقت (`changed`) والإعدادات (`drawSettings`) وخلفية الموج (`Liquid`) ولوحات المهام (`sheet`, `edit`, `pickPdf`) |
| Nav | شريط الأقسام الأربعة و`SettingsPage` |
| Widget | الودجتان، المنبهات (`schedule`)، أوامر الأزرار |
| Notes | إشعار المؤقت وتنبيه تبدل الفترة |
| Pdf | المكتبة `Library`، القارئ `Reader`، `Zoom` (أفقي)، `Strip` (عمودي) |
| Video | قوائم التشغيل والمشغل، إضافة رابط (`askLink`) |
| Sounds / Mixer | نافذة الأصوات / توليدها وخدمة التشغيل |
| Full | ملء الشاشة، شاشة "وقت الراحة" (`announce`)، متابعة العداد (`follow`) |
| Watch | إعادة تلوين الشاشة المفتوحة عند تبدل الفترة |
| Font | خط Cairo، ورسم النص صورة للودجت |
| Kustom | متغيرات الكستار وروابط `studydash://` (toggle, skip, reset, done, next, theme, video, pdf) |

## أي ملفات أفتح؟
| التعديل | الملفات |
|---|---|
| المؤقت والجولات | Timer, MainActivity, Widget |
| المهام | Store, MainActivity (`edit`, `pickPdf`), Widget |
| الإعدادات والإحصاءات | MainActivity (`drawSettings`), Store |
| الألوان والراحة | Theme, Store (`look`), Watch، ورسومات `drawable/{bg,hero,soft,cream}N` (الرقم 5 للراحة) |
| الودجت | Widget, `layout/widget.xml` و`row.xml` **ونسختاهما `_square`**, `xml/widget*_info.xml` |
| PDF | Pdf |
| قوائم التشغيل | Video, assets/lists.html |
| الأصوات | Mixer, Sounds |
| التنقل | Nav, AndroidManifest |
| اللوجو | `drawable/ic_fg, ic_back, ic_mono, ic`, `mipmap-anydpi-v26/` |

## البناء
- Android Studio: افتح المجلد وابنِ (لم يُجرَّب هذا المسار بعد).
- السكربت `tools/build.sh` (بدون Gradle) يحتاج: حزم apt ‏`aapt dalvik-exchange zipalign apksigner openjdk-17-jdk-headless`، وKotlin 2.0.21 من GitHub، و`android.jar` لـ API 33 من مستودع Sable/android-platforms.
- ضع `android.jar` و`debug.jks` ومجلد `kotlinc` بجانب المشروع، ثم: `P=$PWD/StudyDashboard/app/src/main K=$PWD/kotlinc bash build.sh`

## انتبه
- السكربت يستخدم `dx`: ممنوع `compareBy(a, b)` و`thenBy` وأمثالها، فقد سببت انهياراً.
- الودجت لا يقبل `<View>` ولا خطاً مخصصاً (النص يُرسم صورة).
- ارفع رقم الإصدار في `app/build.gradle.kts` و`build.sh` معاً.
- وقّع بنفس `debug.jks` وإلا لزم حذف التطبيق وضاعت البيانات.
- لا يوجد اختبار على جهاز من جهة المطور؛ المستخدم يجرب على جواله (Samsung، LockStar، Keep Me Out).
- معلق: أسفل الودجت (قائمة المهام) يأخذ لون الثيم وقت الراحة (`val th = s.theme` في Widget).
