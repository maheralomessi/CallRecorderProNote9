# Call Recorder Pro

هذا المشروع هو **أساس احترافي لتطبيق تسجيل مكالمات** مع:
- طلب الأذونات اللازمة وقت التشغيل
- خدمة خلفية لمراقبة حالة المكالمة
- تسجيل تلقائي عند بدء المكالمة حسب ما يسمح به النظام
- قائمة بالتسجيلات مع تشغيل / مشاركة / حذف
- خيار تغيير مصدر الصوت
- بناء APK عبر GitHub Actions من الهاتف

## مهم جدًا
لا يمكن ضمان تسجيل **صوت الطرفين 100% على كل أجهزة Samsung Note 9 أو كل إصدارات أندرويد**.
السبب هو قيود النظام والروم والشركة المصنّعة. حتى التطبيقات المشابهة قد تنجح على جهاز وتفشل أو تسجل بصوت منخفض على جهاز آخر.

التطبيق هنا يقدّم:
- أفضل بنية ممكنة كتطبيق أندرويد نظامي
- طلب الأذونات المهمة
- عدة Audio Sources للتجربة
- خدمة مراقبة مستقرة نسبيًا

## الأذونات المستخدمة
- RECORD_AUDIO
- READ_PHONE_STATE
- FOREGROUND_SERVICE
- FOREGROUND_SERVICE_MICROPHONE
- POST_NOTIFICATIONS (أندرويد 13+)
- RECEIVE_BOOT_COMPLETED
- REQUEST_IGNORE_BATTERY_OPTIMIZATIONS

## أفضل إعداد للتجربة على Note 9
بعد تثبيت التطبيق:
1. افتح التطبيق.
2. اضغط Grant permissions.
3. فعّل Auto record.
4. جرّب Audio Source بهذا الترتيب:
   - VOICE_RECOGNITION
   - VOICE_COMMUNICATION
   - MIC
   - CAMCORDER
5. اضغط Disable battery restrictions.
6. اضغط Start background monitor.
7. نفّذ مكالمة اختبار قصيرة.
8. راجع التسجيل الناتج.

## البناء من الهاتف عبر GitHub
### الطريقة الأسرع
1. فك ضغط المشروع.
2. ارفع الملفات إلى مستودع GitHub جديد.
3. افتح تبويب **Actions** في GitHub.
4. شغّل Workflow باسم **Build Android APK**.
5. بعد انتهاء البناء حمّل Artifact باسم **CallRecorderPro-debug-apk**.

### أوامر Termux المقترحة
بعد تثبيت:
- git
- gh

استخدم الأوامر التالية بعد فك المشروع:

```bash
cd ~/storage/downloads/callrecorder_pro
git init
git branch -M main
git add .
git commit -m "Initial call recorder project"
gh repo create CallRecorderPro --public --source=. --remote=origin --push
```

ثم من GitHub:
- افتح المستودع
- ادخل إلى Actions
- شغّل Build Android APK
- نزّل ملف APK من Artifacts

## ملاحظات قانونية
استخدم تسجيل المكالمات فقط عندما يكون ذلك قانونيًا وعند وجود الموافقة المطلوبة حسب منطقتك.
