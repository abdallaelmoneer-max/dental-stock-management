# نشر موقع A2 Dental Supply مجاناً على Firebase Hosting (.web.app)

هذا الموقع يتشارك **نفس قاعدة البيانات وحسابات Google** مع تطبيق الأندرويد ويعمل على الجوال (Android / iPhone) والتابلت والكمبيوتر كـ **PWA** قابل للتثبيت على الشاشة الرئيسية.

## الخطوات لمرة واحدة فقط:

1. افتح **Firebase Console** ← مشروع `gen-lang-client-0880607563` ← **Project Settings** ← **Your apps** ← اضغط أيقونة الويب `</>` لتسجيل Web App جديد وانسخ `apiKey` و `appId`.
2. انسخ ملف `web/.env.example` إلى `web/.env.local` وضع القيمتين:
   ```env
   VITE_FIREBASE_API_KEY=...
   VITE_FIREBASE_APP_ID=...
   ```
3. من نفس لوحة Firebase اذهب إلى **Authentication → Settings → Authorized domains** وتأكد من إضافة نطاق موقعك المجاني:
   - `gen-lang-client-0880607563.web.app`
   - `gen-lang-client-0880607563.firebaseapp.com`
4. من مجلد المشروع على جهازك شغّل:
   ```bash
   cd web && npm install && npm run build
   cd .. && firebase deploy --only hosting --project gen-lang-client-0880607563
   ```
5. سيصبح الموقع متاحاً مجاناً عبر HTTPS على:
   `https://gen-lang-client-0880607563.web.app`

> لتثبيته كتطبيق على iPhone: افتح الرابط في Safari ← **مشاركة (Share)** ← **إضافة إلى الشاشة الرئيسية (Add to Home Screen)**.
> وعلى Android أو الكمبيوتر (Chrome/Edge): اضغط زر **تثبيت** داخل الموقع أو من شريط المتصفح.
