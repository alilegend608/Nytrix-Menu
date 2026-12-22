# 🪪 NYTRIX Menu

### Advanced Minecraft Player Identity & Profile System

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-brightgreen?style=for-the-badge&logo=minecraft" />
  <img src="https://img.shields.io/badge/Java-21-orange?style=for-the-badge&logo=openjdk" />
  <img src="https://img.shields.io/badge/Platform-Paper-blue?style=for-the-badge" />
  <img src="https://img.shields.io/badge/Build-Maven-purple?style=for-the-badge&logo=apachemaven" />
</p>

<p align="center">
  <b>A complete player identity and profile experience inside Minecraft.</b>
</p>

<p align="center">
  <a href="#english">English</a> •
  <a href="#فارسی">فارسی</a>
</p>

---

# English

## 📌 Overview

**NYTRIX ID** is an advanced player identity and profile system designed for Minecraft Paper servers.

It allows players to create and customize their own identities, view statistics, showcase achievements, manage friends, and explore other players' profiles through an interactive Minecraft GUI.

Everything works directly inside Minecraft. No website or external dashboard is required.

## ✨ Features

| Feature | Description |
|---|---|
| 👤 Player Profiles | Personal player identity and profile |
| 📊 Statistics | Display player statistics |
| 🏆 Achievements | Achievement and progress system |
| 🎨 Customization | Personal colors, symbols and badges |
| 🖼️ Showcase | Display selected achievements |
| 👥 Friends | Friend requests and friend lists |
| 🔒 Privacy | Control profile visibility |
| ⚙️ Settings | Personal profile settings |
| 🗄️ SQLite | Persistent profile storage |
| 🔌 Integrations | Optional LuckPerms and PlaceholderAPI |
| ⌨️ Future G Key | Architecture prepared for a Fabric client mod |

## 🎮 Profile GUI

NYTRIX ID uses native Minecraft inventory menus.

The main menu provides access to:

- Player identity
- Statistics
- Achievements
- Showcase
- Friends
- Customization
- Settings

All menus are designed to be configurable through YAML files.

## 👤 Player Identity

Each player has a profile containing:

- UUID
- Username
- Display name
- Rank and group
- Identity level
- Playtime
- Selected badge
- Profile color
- Profile symbol

## 📊 Statistics

The statistics system supports:

- Playtime
- Kills
- Deaths
- Wins
- Losses
- Blocks broken
- Distance travelled

Statistics are collected from available server data. Unsupported statistics should not display fabricated values.

## 🏆 Achievement System

The achievement system supports:

- Custom achievement IDs
- Display names
- Descriptions
- Custom icons
- Progress tracking
- Completion status
- Optional rewards

## 🎨 Customization

Players can customize their profiles with:

- Profile colors
- Profile symbols
- Selected badges
- Showcase achievements
- Profile visibility

All customization options are validated by the server.

## 👥 Friends System

The friends system includes:

- Send friend requests
- Accept requests
- Reject requests
- Remove friends
- View friend lists
- Online status

## 🔒 Privacy System

Players can control their profile visibility.

When viewing another player's profile, private information and editing controls are hidden according to their settings.

## ⌨️ Future G Key Support

The project is designed to support a future Fabric client mod.

The planned client mod can:

- Detect the `G` key.
- Request player profile data.
- Open a custom graphical interface.
- Display identity information.
- Send permitted customization actions.

**Important:** A Paper plugin alone cannot detect arbitrary client keyboard presses. G-key support requires a client-side mod.

## 📋 Commands

| Command | Description |
|---|---|
| `/nytrixid` | Open your profile |
| `/nytrixid <player>` | View another player's profile |
| `/nytrixid reload` | Reload configuration |
| `/nytrixid admin` | Open admin tools |
| `/profile` | Profile command alias |

## 🔐 Permissions

| Permission | Description |
|---|---|
| `nytrixid.use` | Open own profile |
| `nytrixid.view` | View other profiles |
| `nytrixid.customize` | Customize profile |
| `nytrixid.friends` | Use friends system |
| `nytrixid.admin` | Access admin features |
| `nytrixid.reload` | Reload plugin |

## 🔌 Integrations

### LuckPerms

Optional integration for retrieving player groups and prefixes.

### PlaceholderAPI

Available placeholders:

| Placeholder | Description |
|---|---|
| `%nytrixid_level%` | Player identity level |
| `%nytrixid_playtime%` | Player playtime |
| `%nytrixid_kills%` | Player kills |
| `%nytrixid_deaths%` | Player deaths |
| `%nytrixid_wins%` | Player wins |
| `%nytrixid_friends%` | Friend count |
| `%nytrixid_badge%` | Selected badge |
| `%nytrixid_color%` | Profile color |

## 📁 Configuration Files

```text
plugins/
└── NYTRIX-ID/
    ├── config.yml
    ├── menus.yml
    ├── messages.yml
    ├── achievements.yml
    ├── statistics.yml
    └── database/
        └── profiles.db
```

| File | Purpose |
|---|---|
| `config.yml` | Main plugin settings |
| `menus.yml` | GUI configuration |
| `messages.yml` | Player-facing messages |
| `achievements.yml` | Achievement definitions |
| `statistics.yml` | Statistics settings |
| `profiles.db` | SQLite profile database |

## 📥 Installation

1. Install Java 21 or newer.
2. Install Paper 1.21 or newer.
3. Download the NYTRIX ID JAR.
4. Put the JAR inside your server's `plugins` folder.
5. Start or restart your server.
6. Configure the generated files.
7. Use `/nytrixid` to open your profile.

## 🛠️ Building

Requirements:

- Java 21
- Maven 3.9+

Build the project:

```bash
git clone YOUR_REPOSITORY_URL
cd NYTRIX-ID
mvn clean package
```

The compiled JAR will be available in:

```text
target/
```

## ⚡ Performance & Security

NYTRIX ID is designed with performance and security in mind.

- UUID-based player identification.
- Prepared SQL statements.
- Efficient profile data caching.
- Asynchronous database operations.
- Bukkit API access restricted to the main thread.
- GUI interaction protection.
- Input validation.
- Safe optional dependency handling.
- Proper resource cleanup.

## ⚠️ Compatibility

| Component | Requirement |
|---|---|
| Minecraft | 1.21+ |
| Server | Paper |
| Java | 21+ |
| Build | Maven |
| Database | SQLite |
| LuckPerms | Optional |
| PlaceholderAPI | Optional |
| Fabric Mod | Future optional component |

---

# فارسی

## 📌 معرفی

**NYTRIX ID** یک سیستم پیشرفته هویت و پروفایل بازیکنان برای سرورهای Minecraft است.

بازیکنان می‌توانند پروفایل اختصاصی خودشان را بسازند، آمار بازی را مشاهده کنند، دستاوردهای خود را نمایش دهند، دوستانشان را مدیریت کنند و پروفایل سایر بازیکنان را ببینند.

تمام امکانات نسخه اول مستقیماً داخل Minecraft اجرا می‌شوند و نیازی به سایت یا پنل خارجی نیست.

## ✨ امکانات

| قابلیت | توضیحات |
|---|---|
| 👤 پروفایل بازیکن | هویت اختصاصی هر بازیکن |
| 📊 آمار | نمایش آمار بازی |
| 🏆 دستاوردها | سیستم Achievement |
| 🎨 شخصی‌سازی | رنگ، نماد و Badge |
| 🖼️ Showcase | نمایش دستاوردهای منتخب |
| 👥 دوستان | درخواست و مدیریت دوستان |
| 🔒 حریم خصوصی | کنترل نمایش پروفایل |
| ⚙️ تنظیمات | تنظیمات اختصاصی |
| 🗄️ SQLite | ذخیره اطلاعات بازیکنان |
| 🔌 اتصال‌ها | پشتیبانی اختیاری از LuckPerms و PlaceholderAPI |
| ⌨️ کلید G | زیرساخت آماده برای مود Fabric آینده |

## 🎮 منوی پروفایل

تمام امکانات از طریق منوهای اختصاصی Minecraft قابل دسترسی هستند.

منوی اصلی شامل:

- اطلاعات بازیکن
- آمار
- دستاوردها
- Showcase
- دوستان
- شخصی‌سازی
- تنظیمات

## 👤 هویت بازیکن

هر بازیکن دارای پروفایل اختصاصی است که شامل اطلاعات زیر می‌شود:

- UUID
- نام بازیکن
- نام نمایشی
- رنک
- سطح هویت
- مدت‌زمان بازی
- Badge انتخاب‌شده
- رنگ پروفایل
- نماد اختصاصی

## 📊 سیستم آمار

امکانات آماری:

- مدت‌زمان بازی
- کیل‌ها
- مرگ‌ها
- بردها
- باخت‌ها
- بلاک‌های شکسته‌شده
- مسافت طی‌شده

## 🏆 سیستم دستاوردها

امکانات:

- ساخت Achievement اختصاصی
- تعیین نام و توضیحات
- آیکون اختصاصی
- نمایش پیشرفت
- وضعیت تکمیل
- پاداش اختیاری

## 🎨 شخصی‌سازی

بازیکنان می‌توانند رنگ، نماد، Badge و دستاوردهای نمایشی خود را انتخاب کنند.

## 👥 سیستم دوستان

- ارسال درخواست دوستی
- قبول درخواست
- رد درخواست
- حذف دوست
- مشاهده لیست دوستان
- وضعیت آنلاین بودن

## 🔒 حریم خصوصی

بازیکنان می‌توانند مشخص کنند چه اطلاعاتی از پروفایل آن‌ها برای دیگران قابل مشاهده باشد.

## ⌨️ پشتیبانی از کلید G

در معماری پروژه، امکان اتصال یک مود اختصاصی Fabric در آینده در نظر گرفته شده است.

با این مود بازیکن می‌تواند با فشردن کلید `G` رابط گرافیکی پروفایل را باز کند.

توجه: این قابلیت به مود سمت کلاینت نیاز دارد و در نسخه عادی Paper به‌تنهایی قابل پیاده‌سازی نیست.

## 📋 دستورات و دسترسی‌ها

دستورات:

| دستور | کاربرد |
|---|---|
| `/nytrixid` | باز کردن پروفایل |
| `/nytrixid <player>` | مشاهده پروفایل دیگران |
| `/nytrixid reload` | بارگذاری مجدد تنظیمات |
| `/nytrixid admin` | ابزارهای مدیریت |
| `/profile` | دستور جایگزین |

دسترسی‌ها:

| Permission | کاربرد |
|---|---|
| `nytrixid.use` | استفاده از پروفایل |
| `nytrixid.view` | مشاهده پروفایل دیگران |
| `nytrixid.customize` | شخصی‌سازی |
| `nytrixid.friends` | سیستم دوستان |
| `nytrixid.admin` | امکانات مدیریتی |
| `nytrixid.reload` | Reload پلاگین |

## 📁 فایل‌های تنظیمات

```text
plugins/NYTRIX-ID/
├── config.yml
├── menus.yml
├── messages.yml
├── achievements.yml
├── statistics.yml
└── database/
    └── profiles.db
```

## 📥 نصب

1. Java 21 یا بالاتر نصب کنید.
2. سرور Paper نسخه 1.21 یا بالاتر داشته باشید.
3. فایل JAR پلاگین را دانلود کنید.
4. آن را در پوشه `plugins` قرار دهید.
5. سرور را اجرا یا Restart کنید.
6. فایل‌های تنظیمات را ویرایش کنید.
7. با دستور `/nytrixid` پروفایل را باز کنید.

## 🛠️ ساخت پروژه

```bash
git clone YOUR_REPOSITORY_URL
cd NYTRIX-ID
mvn clean package
```

فایل خروجی در پوشه `target` قرار می‌گیرد.

## ⚡ عملکرد و امنیت

- شناسایی بازیکنان با UUID
- استفاده از Prepared Statements
- کش اطلاعات پروفایل
- پردازش غیرهم‌زمان دیتابیس
- محافظت از منوها
- اعتبارسنجی ورودی‌ها
- مدیریت صحیح منابع

---

<p align="center">
  <b>NYTRIX ID</b>
  <br>
  Your Identity. Your Profile. Your World.
</p>
