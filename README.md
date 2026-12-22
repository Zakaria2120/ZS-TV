# ZS TV

تطبيق أندرويد مستقل لعرض القنوات الرياضية والمباريات من Firebase Realtime Database، مع مشغل فيديو داخل التطبيق.

## المزايا الحالية
- واجهة داكنة باسم وشعار ZS TV.
- صفحات الرئيسية، المباريات، القنوات، والبحث.
- قراءة القنوات والمباريات من Firebase Realtime Database.
- تشغيل روابط الفيديو داخل التطبيق عبر AndroidX Media3.
- GitHub Actions يبني APK تجريبياً عند كل تحديث على فرع main.

> التطبيق لا يوفّر روابط بث جاهزة. أضف فقط القنوات والمصادر التي تملك حق استخدامها أو التي تسمح شروطها بإعادة البث/المشاهدة داخل تطبيقك.

## Firebase data structure

قاعدة البيانات مضبوطة افتراضياً على عنوان Realtime Database الذي سبق تزويدنا به. يستعمل التطبيق المسارين:
- `/channels.json`
- `/matches.json`

مثال على `channels`:

```json
{
  "channels": {
    "channel_1": {
      "name": "اسم القناة",
      "category": "football",
      "streamUrl": "https://your-authorized-stream.example/playlist.m3u8",
      "isLive": true
    }
  }
}
```

مثال على `matches`:

```json
{
  "matches": {
    "match_1": {
      "home": "الفريق الأول",
      "away": "الفريق الثاني",
      "league": "اسم البطولة",
      "time": "2026-12-25 20:00",
      "status": "قريباً"
    }
  }
}
```

يمكن أيضاً أن تكون قيمة كل مسار مصفوفة JSON. الحقول البديلة المدعومة للقنوات: `title` أو `channelName` للاسم، و`sport` أو `type` للتصنيف، و`url` أو `playUrl` للرابط. وللمباريات: `homeTeam` أو `team1`، و`awayTeam` أو `team2`، و`competition` أو `tournament`، و`startTime` أو `date`.

## Build APK
من GitHub افتح تبويب **Actions** ثم اختار **Build ZS TV APK**. من بعد ما ينجح البناء، حمّل الملف من قسم **Artifacts** باسم `ZS-TV-debug-APK`.

ملاحظة: النسخة الناتجة Debug APK للتجربة والتثبيت اليدوي، وليست نسخة متجر موقعة للنشر.
