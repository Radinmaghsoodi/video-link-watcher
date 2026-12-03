# 🎬 Video Link Watcher

اسکریپت پایتون برای استخراج **لینک دانلود مستقیم** ویدیویی که در گوگل کروم در حال پخش است.
( نویسنده: **Radin / رادین**)

---

## 📌 این پروژه چه کاری می‌کند؟

1. به یک کروم در حال اجرا از طریق **CDP** (Chrome DevTools Protocol) وصل می‌شود.
2. دو کار را همزمان انجام می‌دهد:
   - درخواست‌های شبکهٔ همهٔ تب‌ها را شنود می‌کند (`video/*`، `.mp4`، `.m3u8`، `.mpd` و ...).
   - تگ‌های `<video>` در حال پخش (شامل iframeها) را بررسی می‌کند.
3. لینک پیدا شده را در ترمینال با خروجی رنگی و مرتب نشان می‌دهد.
4. لینک‌ها را با شمارهٔ ویدیو، نوع، حجم و زمان در فایل `links.txt` ذخیره می‌کند.

| رنگ | نوع | توضیح |
|---|---|---|
| 🟢 سبز | Direct link | لینک مستقیم، قابل دانلود |
| 🟡 زرد | HLS / DASH | استریم تکه‌تکه، با `yt-dlp` یا `ffmpeg` دانلود شود |
| 🔴 قرمز | BLOB | قابل دانلود مستقیم نیست |

---

## 🧩 پیش‌نیازها

- پایتون **3.8 یا بالاتر**
- گوگل کروم (یا Chromium)
- اتصال اینترنت برای نصب پکیج‌ها

> نیازی به اجرای `playwright install` نیست، چون اسکریپت به کروم نصب‌شدهٔ شما وصل می‌شود.

---

## 📁 ساختار پروژه

```
video-link-watcher/
├── watch_video.py      # اسکریپت اصلی
├── requirements.txt    # پکیج‌های لازم
├── .gitignore
└── README.md
```

---

# 🪟 آموزش روی ویندوز

### ۱) نصب پایتون
از `python.org/downloads` دانلود کنید. هنگام نصب **حتماً** تیک `Add python.exe to PATH` را بزنید.

### ۲) دریافت پروژه
```bat
git clone https://github.com/<Radinmaghsoodi>/video-link-watcher.git
cd video-link-watcher
```

### ۳) ساخت محیط مجازی و نصب پکیج‌ها
```bat
python -m venv venv
venv\Scripts\activate
python -m pip install -r requirements.txt
```

### ۴) بستن همهٔ کروم‌ها
```bat
taskkill /F /IM chrome.exe
```
(اگر نوشت پروسه‌ای پیدا نشد، مشکلی نیست.)

### ۵) باز کردن کروم با پورت دیباگ
```bat
"C:\Program Files\Google\Chrome\Application\chrome.exe" --remote-debugging-port=9222 --user-data-dir="C:\chrome-debug"
```
اگر مسیر پیدا نشد:
```bat
"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe" --remote-debugging-port=9222 --user-data-dir="C:\chrome-debug"
```

### ۶) اجرای اسکریپت
در **یک CMD دوم** (CMD اول را نبندید):
```bat
cd video-link-watcher
venv\Scripts\activate
python watch_video.py
```

### ۷) پخش ویدیو
در همان کروم جدید، سایت را باز کنید و ویدیو را پلی کنید. لینک در ترمینال نمایش داده می‌شود و در `links.txt` ذخیره می‌شود.

---

# 🐧 آموزش روی لینوکس

### ۱) نصب پیش‌نیازها (Ubuntu / Debian)
```bash
sudo apt update
sudo apt install -y python3 python3-pip python3-venv git
```

### ۲) دریافت پروژه
```bash
git clone https://github.com/<Radinmaghsoodi>/video-link-watcher.git
cd video-link-watcher
```

### ۳) ساخت محیط مجازی و نصب پکیج‌ها
```bash
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
```

### ۴) باز کردن کروم با پورت دیباگ
ابتدا همهٔ پنجره‌های کروم را ببندید، بعد در **ترمینال اول**:
```bash
google-chrome --remote-debugging-port=9222 --user-data-dir=/tmp/chrome-debug
```
اگر `google-chrome` شناخته نشد، `chromium` یا `chromium-browser` را امتحان کنید.

### ۵) اجرای اسکریپت
در **ترمینال دوم** (`Ctrl + Alt + T`):
```bash
cd video-link-watcher
source venv/bin/activate
python watch_video.py
```

### ۶) پخش ویدیو
در کروم جدید ویدیو را پلی کنید؛ لینک در ترمینال ظاهر می‌شود.

---

## 💾 دانلود لینک‌های پیدا شده

لینک مستقیم (سبز):
```bash
curl -L -o video.mp4 "LINK"
```

استریم (زرد):
```bash
python -m pip install yt-dlp
yt-dlp "LINK"
# یا
ffmpeg -i "LINK" -c copy out.mp4
```

---

## 🧠 چرا باید کروم جدید باز شود؟

- پارامتر `--remote-debugging-port=9222` پورت کنترل (CDP) را فعال می‌کند. کرومِ عادی این پورت را ندارد و بعد از اجرا هم نمی‌شود فعالش کرد.
- در نسخه‌های جدید کروم، دیباگ روی پروفایل پیش‌فرض غیرفعال است (دلایل امنیتی)، پس `--user-data-dir` جدا لازم است. نتیجه: کروم جدید پروفایل تمیز دارد و باید دوباره در سایت لاگین کنید.
- اگر کروم از قبل باز باشد، پارامترها اعمال نمی‌شوند؛ پس ابتدا همه را ببندید.

---

## 🛠️ عیب‌یابی

| مشکل | راه‌حل |
|---|---|
| `python is not recognized` | پایتون را دوباره نصب کنید و تیک PATH را بزنید |
| `Could not connect to Chrome` | کروم را با `--remote-debugging-port=9222` باز کنید و کروم‌های دیگر را ببندید |
| `externally-managed-environment` (لینوکس) | از `venv` استفاده کنید (مرحلهٔ ۳) |
| لینکی پیدا نشد | ویدیو را از ابتدا پلی کنید یا صفحه را رفرش کنید |
| لینک `blob:` است | سایت از MSE استفاده می‌کند؛ بخش Network Request را ببینید |
| لینک بیرون از مرورگر کار نمی‌کند | توکن/Referer/کوکی لازم است یا لینک منقضی شده؛ بلافاصله دانلود کنید |
| متن فارسی در CMD خراب است | از Windows Terminal استفاده کنید؛ نام انگلیسی `Radin` همیشه درست نمایش داده می‌شود |

---

## ⚠️ نکات مهم

- لینک‌ها معمولاً `expire` و `token` دارند و بعد از مدتی **منقضی** می‌شوند.
- ویدیوهای **DRM** (مثل Netflix) با این روش قابل دریافت نیستند.
- فایل `links.txt` توکن‌های موقت دارد و عمداً در `.gitignore` قرار گرفته؛ آن را در گیت آپلود نکنید.
- پورت 9222 به کروم کنترل کامل می‌دهد؛ بعد از کار، کروم دیباگ را ببندید.
- این پروژه صرفاً **آموزشی** است. فقط محتوایی را دانلود کنید که اجازهٔ دانلودش را دارید و قوانین سایت و حق کپی‌رایت را رعایت کنید.

---

## 👤 نویسنده

**Radin (رادین)** 
