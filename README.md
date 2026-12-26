# سكون (Sukoon)

تطبيق أندرويد لقفل وتجميد التطبيقات في الخلفية **بدون روت وبدون VPN** (وبدون صلاحية إنترنت نهائياً).

## التحميل المباشر (1.2 MB)
- [تحميل Sukoon-v1.0.apk](https://raw.githubusercontent.com/khaledl01227084456-glitch/sukoon-app/main/releases/Sukoon-v1.0.apk)
- صفحة الملف على GitHub: https://github.com/khaledl01227084456-glitch/sukoon-app/blob/main/releases/Sukoon-v1.0.apk

## الأوضاع المتاحة
1. **تجميد كامل (عبر Shizuku):** يجمد التطبيق (`pm disable-user --user 0`) ويوقفه فوراً — صفر خلفية، صفر إنترنت، وصفر تشغيل تلقائي، وتعود التطبيقات فوراً بضغطة زر واحدة.
2. **إيقاف عميق + منع الخلفية والشبكة (عبر Shizuku):** يبقي الأيقونة ظاهرة ويقيد العمل في الخلفية وبيانات الخلفية عبر `appops` و `netpolicy` بدون VPN.
3. **إيقاف إجباري تلقائي (إمكانية الوصول):** بديل سريع بدون Shizuku وبدون VPN.

## الصلاحيات
- `QUERY_ALL_PACKAGES` (لعرض التطبيقات المثبتة حتى تختار منها)
- `moe.shizuku.manager.permission.API_V23` (اختياري للعمل مع Shizuku)
- **لا توجد أي صلاحية `VPN` أو `INTERNET`.**

## البناء محلياً
```bash
gradle assembleRelease
```
