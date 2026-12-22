# NYTRIX ID

Player identity and profile system for **Paper 1.21+** (Java 21). Everything runs inside Minecraft with a native inventory GUI. There is no web panel and no external dashboard.

* [English](#english)
* [فارسی](#فارسی)

---

## English

### Status (read this first)

The source code in this repository was written but **has not been compiled or run by its author**. No JAR is included. Build it yourself with the commands below. If the compiler reports a problem, treat it as a bug and fix it. Nothing in this README claims a feature that is missing from the source, but a clean build and an in-game test are still your first step.

### Features

| Area | What is implemented |
|---|---|
| Opening | `/nytrixid`, `/profile`, `/nytrixid <player>`, configurable right-click item |
| GUI | Main hub, Profile, Statistics, Achievements, Showcase, Friends, Customization, Settings, option pickers (color / symbol / badge) |
| GUI safety | Every click and drag in a menu is cancelled (shift-click, number keys, double-click, drag, creative). Click cooldown. GUI items are tagged and swept from inventories |
| Statistics | Playtime, player kills, mob kills, deaths, distance (from Minecraft's own statistics), blocks broken (counted by the plugin). Wins/losses are **external**: shown only after another plugin or an admin recorded them |
| Achievements | ID, name, description, icon, progress, completion, optional console-command rewards. Types: `STAT`, `FRIENDS`, `MANUAL` |
| Showcase | Pin completed achievements and one badge |
| Customization | Color, symbol, badge, visibility, showcase. All validated on the server (permissions, unlock state, limits) |
| Friends | Request, accept, reject, cancel, remove, list, online status, duplicate protection, limits, offline players |
| Privacy | `PUBLIC` / `FRIENDS` / `PRIVATE` profiles, hide statistics / showcase / online status. Admins with `nytrixid.admin` bypass privacy |
| Storage | SQLite through a `Storage` interface, prepared statements, indexes, one dedicated storage thread, atomic friend transactions |
| Integrations | LuckPerms (group and prefix), PlaceholderAPI (optional, safe fallbacks) |
| Fabric | Plugin-message bridge (`nytrixid:main`) the future mod will use. **No Fabric mod exists yet** and the plugin does not fake key detection |

### Requirements

* Paper 1.21 or newer
* Java 21
* Maven 3.9+ (to build)
* Optional: LuckPerms, PlaceholderAPI

### Build

```bash
cd nytrix-id
mvn clean package
```

The JAR is created at `target/NYTRIX-ID-1.0.0.jar`. The SQLite JDBC driver is **not** shaded. It is declared under `libraries:` in `plugin.yml`, and Paper downloads it from Maven Central on first start (the server needs internet access once).

### Installation

1. Copy `NYTRIX-ID-1.0.0.jar` into `plugins/`.
2. Start the server. The folder `plugins/NYTRIX-ID/` is created:

```
plugins/NYTRIX-ID/
├── config.yml
├── menus.yml
├── messages.yml
├── achievements.yml
├── statistics.yml
└── database/
    └── profiles.db
```

3. Edit the files and run `/nytrixid reload` (storage type and PlaceholderAPI registration need a restart).

Every YAML file starts with the comment `# Powered By Nytrix`. It is only a comment and is never shown to players.

### Configuration notes

* `menus.yml`: every item has `slot`, `material`, `name`, `lore` and optional `glow`. To hide an item use `enabled: false` (deleting a key falls back to the bundled default).
* `statistics.yml`: `source` is `VANILLA`, `TRACKED` or `EXTERNAL`. `VANILLA` entries list Bukkit `Statistic` constants that are summed.
* `achievements.yml`: also contains the `badges` section. A badge unlocks through an achievement and/or a permission.
* `config.yml`: feature toggles, colors, symbols, level formula, friend limits, open item.

### Commands

| Command | Description | Permission |
|---|---|---|
| `/nytrixid` | Open your profile | `nytrixid.use` |
| `/nytrixid <player>` or `/nytrixid view <player>` | View another profile | `nytrixid.view` |
| `/nytrixid friend <add\|accept\|reject\|cancel\|remove\|list> [player]` | Friends | `nytrixid.friends` |
| `/nytrixid item` | Get the profile item | `nytrixid.use` |
| `/nytrixid reload` | Reload configuration | `nytrixid.reload` |
| `/nytrixid admin stat <add\|set> <player> <key> <value>` | Record an external statistic (player must be online) | `nytrixid.admin` |
| `/nytrixid admin grant\|revoke <player> <id>` | Grant or revoke an achievement | `nytrixid.admin` |
| `/nytrixid admin save` | Save all online profiles | `nytrixid.admin` |
| `/profile` | Alias of `/nytrixid` | |

A player named `reload`, `admin`, `friend`, `item` or `help` must be opened with `/nytrixid view <name>`.

### Permissions

| Permission | Default | Meaning |
|---|---|---|
| `nytrixid.use` | true | Open own profile, settings, item |
| `nytrixid.view` | true | View other profiles |
| `nytrixid.customize` | true | Color, symbol, badge, showcase |
| `nytrixid.friends` | true | Friend system |
| `nytrixid.reload` | op | Reload |
| `nytrixid.admin` | op | Admin commands, bypass privacy (includes all of the above) |

Optional permissions from the default config: `nytrixid.color.white`, `nytrixid.symbol.crown`, `nytrixid.badge.supporter`.

### Placeholders (PlaceholderAPI)

| Placeholder | Value | Fallback |
|---|---|---|
| `%nytrixid_level%` | Identity level | `1` |
| `%nytrixid_playtime%` | Formatted playtime | `placeholders.fallback-text` |
| `%nytrixid_kills%` `%nytrixid_deaths%` `%nytrixid_wins%` `%nytrixid_losses%` | Statistic value | `placeholders.fallback-number` |
| `%nytrixid_friends%` | Number of friends | `placeholders.fallback-number` |
| `%nytrixid_badge%` | Badge symbol | `placeholders.no-badge` |
| `%nytrixid_badge_name%` | Badge name without colors | `placeholders.no-badge` |
| `%nytrixid_color%` | Profile color as `#rrggbb` | default color |
| `%nytrixid_color_code%` | Profile color as `&#rrggbb` | default color |
| `%nytrixid_color_name%`, `%nytrixid_symbol%` | Color name, symbol | `placeholders.fallback-text` |

Placeholders read cached data only, so they never block the server. They work for online players.

### Developer API (other plugins)

```java
NytrixIdApi.addStat(player.getUniqueId(), "wins", 1);   // EXTERNAL statistics only, main thread
NytrixIdApi.setStat(uuid, "losses", 3);
NytrixIdApi.grantAchievement(uuid, "champion");
NytrixIdApi.getProfile(uuid);                            // read-only copy
NytrixIdApi.openProfile(player);
```

Statistics whose source is `VANILLA` cannot be written. The plugin reads those from Minecraft.

### Fabric client mod: architecture and protocol

**What a Paper plugin cannot do:** detect the G key. Only a client mod can. NYTRIX ID therefore does not try. It exposes a small authenticated-by-the-game protocol over a plugin-message channel, and the future mod will use it:

```
Fabric client mod                          Paper plugin (NYTRIX ID)
  detects G key
  sends request_profile / open_gui  ---->  validates, rate limits, applies privacy
  renders its own GUI              <----   profile / options / result / error
```

**Channel:** `nytrixid:main` (configurable under `fabric.channel`; can be disabled with `features.fabric-bridge`).

**Frame:** `DataOutputStream.writeUTF(type)` then `writeUTF(jsonBody)`. Maximum incoming size 4096 bytes, at most 10 messages per second per player. Protocol version: `1`.

Client to server:

| type | body | Effect |
|---|---|---|
| `hello` | `{}` | Reply `hello` with `protocol`, `server`, `features` |
| `request_profile` | `{"target":"<name or uuid>"}` (optional, empty = self) | Reply `profile` or `error` |
| `request_options` | `{}` | Reply `options` (colors, symbols, badges with `unlocked`, visibilities, `showcaseLimit`) |
| `open_gui` | `{"target":"..."}` (optional) | Opens the native inventory GUI |
| `set_color` | `{"id":"purple"}` | Reply `result`, then `profile` if ok |
| `set_symbol` | `{"id":"star"}` (null or empty removes) | same |
| `set_badge` | `{"id":"hunter"}` (null or empty removes) | same |
| `set_visibility` | `{"value":"PUBLIC\|FRIENDS\|PRIVATE"}` | same |
| `set_showcase` | `{"ids":["first_blood","miner"]}` | same |

Server to client: `hello`, `profile`, `options`, `result` (`action`, `ok`, `code`), `error` (`code`).

`result.code` values: `ok`, `invalid`, `no_permission`, `locked`, `limit`, `disabled`. `error.code` values: `private`, `not_found`, `no_permission`, `loading`, `unknown_type`, `internal_error`.

The `profile` JSON follows the same privacy rules as the GUI: hidden fields are left out entirely. Implementation: `ir.nytrix.id.api.FabricBridge` and `ProfileJson`.

### Architecture

```
ir.nytrix.id
├── NytrixIdPlugin          lifecycle, wiring, reload, timers
├── config/                 ConfigManager, Settings, Messages, MenuConfig, ItemSpec
├── model/                  PlayerProfile and records (no Bukkit objects)
├── storage/                Storage interface, SqliteStorage, StorageExecutor, MainThread
├── service/                ProfileService (cache), Friend, Achievement, Statistics, Customization,
│                           Rank, Level, ProfileAccess (privacy), ProfileInfo, ProfileOpener, OpenItem
├── gui/                    Menu, PaginatedMenu, MenuListener + the eight menus and option picker
├── listener/               Connection, OpenItem, Stats
├── command/                NytrixIdCommand
├── integration/            LuckPerms provider, PlaceholderAPI expansion (loaded only when installed)
└── api/                    NytrixIdApi, FabricBridge, ProfileJson
```

Threading rules: the database is only touched on the `NytrixID-Storage` thread (and in `AsyncPlayerPreLoginEvent`, which is already asynchronous). Bukkit objects are never passed to it. Profiles are deep-copied before saving. Results return to the main thread through `MainThread`.

### Honest limitations

* Wins and losses are not collected automatically. Minecraft has no such statistic.
* Blocks broken counts only from installation onwards and ignores creative mode.
* Admin statistic and achievement commands need the target to be online.
* Friend requests to a player who never joined the server are refused (unknown player).
* Only SQLite is implemented. The `Storage` interface is ready for more backends.
* The Fabric mod itself is not part of this project.

---

## فارسی

### وضعیت (ابتدا بخوانید)

کد این پروژه نوشته شده ولی **توسط نویسنده کامپایل یا اجرا نشده است** و فایل JAR آماده همراه آن نیست. پروژه را با دستورهای زیر خودتان بسازید. اگر کامپایلر خطایی نشان داد، آن را یک باگ در نظر بگیرید و رفع کنید. اولین قدم شما باید یک بیلد موفق و یک تست داخل بازی باشد.

### امکانات

* باز کردن پروفایل با `/nytrixid`، `/profile`، `/nytrixid <player>` و یک آیتم قابل تنظیم (کلیک راست).
* رابط کاملاً داخل ماینکرفت (GUI اینونتوری) با ظاهر بنفش/تیره؛ بدون وب‌سایت و پنل بیرونی.
* منوها: منوی اصلی، پروفایل، آمار، دستاوردها، ویترین، دوستان، شخصی‌سازی، تنظیمات.
* محافظت کامل GUI: همهٔ کلیک‌ها و درگ‌ها لغو می‌شوند (شیفت‌کلیک، کلیدهای عددی، دابل‌کلیک، درگ) و آیتم‌های منو قابل برداشتن یا کپی شدن نیستند.
* آمار: زمان بازی، کشتن بازیکن، کشتن موجودات، مرگ، مسافت و بلوک‌های شکسته‌شده. **برد و باخت** به‌صورت خودکار جمع نمی‌شود؛ فقط وقتی نمایش داده می‌شود که افزونهٔ دیگری یا ادمین آن را ثبت کرده باشد. هیچ داده‌ای ساختگی نیست.
* دستاوردها با پیشرفت، پاداش اختیاری (دستور کنسول) و نشان‌ها (Badge).
* شخصی‌سازی: رنگ، نماد، نشان، دید پروفایل و ویترین، همگی سمت سرور اعتبارسنجی می‌شوند.
* دوستان: درخواست، پذیرش، رد، لغو، حذف، لیست، وضعیت آنلاین، جلوگیری از درخواست تکراری و پشتیبانی از بازیکنان آفلاین.
* حریم خصوصی: عمومی / فقط دوستان / خصوصی، و مخفی کردن آمار، ویترین و وضعیت آنلاین.
* ذخیره‌سازی SQLite با رابط `Storage` برای افزودن بک‌اندهای دیگر در آینده، عملیات غیرهمزمان روی یک ترد مخصوص.
* یکپارچگی اختیاری با LuckPerms و PlaceholderAPI. افزونه بدون آن‌ها هم کار می‌کند.

### پیش‌نیازها

Paper نسخهٔ 1.21 یا بالاتر، Java 21 و Maven 3.9 به بالا (برای ساخت).

### ساخت

```bash
cd nytrix-id
mvn clean package
```

فایل خروجی: `target/NYTRIX-ID-1.0.0.jar`. درایور SQLite داخل JAR قرار نمی‌گیرد؛ در `plugin.yml` تعریف شده و Paper در اولین اجرا آن را از Maven Central دانلود می‌کند (یک بار به اینترنت نیاز است).

### نصب

۱. فایل JAR را در پوشهٔ `plugins/` قرار دهید.
۲. سرور را اجرا کنید تا پوشهٔ `plugins/NYTRIX-ID/` با فایل‌های `config.yml`، `menus.yml`، `messages.yml`، `achievements.yml`، `statistics.yml` و `database/profiles.db` ساخته شود.
۳. فایل‌ها را ویرایش کنید و `/nytrixid reload` را بزنید.

در ابتدای هر فایل YAML فقط یک کامنت `# Powered By Nytrix` وجود دارد و هرگز به بازیکن نمایش داده نمی‌شود.

### دستورها

| دستور | توضیح | دسترسی |
|---|---|---|
| `/nytrixid` | باز کردن پروفایل خود | `nytrixid.use` |
| `/nytrixid <player>` | دیدن پروفایل دیگران | `nytrixid.view` |
| `/nytrixid friend <add/accept/reject/cancel/remove/list> [player]` | سیستم دوستان | `nytrixid.friends` |
| `/nytrixid item` | دریافت آیتم پروفایل | `nytrixid.use` |
| `/nytrixid reload` | بارگذاری مجدد تنظیمات | `nytrixid.reload` |
| `/nytrixid admin ...` | ابزار ادمین (آمار، اعطا/پس‌گیری دستاورد، ذخیره) | `nytrixid.admin` |
| `/profile` | میان‌بر `/nytrixid` | |

### دسترسی‌ها

| دسترسی | پیش‌فرض | کاربرد |
|---|---|---|
| `nytrixid.use` | همه | پروفایل خود، تنظیمات، آیتم |
| `nytrixid.view` | همه | دیدن پروفایل دیگران |
| `nytrixid.customize` | همه | شخصی‌سازی |
| `nytrixid.friends` | همه | دوستان |
| `nytrixid.reload` | اپراتور | ریلود |
| `nytrixid.admin` | اپراتور | ابزار ادمین و عبور از محدودیت حریم خصوصی |

### پلیس‌هولدرها

`%nytrixid_level%`، `%nytrixid_playtime%`، `%nytrixid_kills%`، `%nytrixid_deaths%`، `%nytrixid_wins%`، `%nytrixid_friends%`، `%nytrixid_badge%`، `%nytrixid_color%`. در صورت نبود داده، مقدار جایگزین امن (قابل تنظیم در `config.yml`) برگردانده می‌شود.

### ماد Fabric در آینده

افزونهٔ Paper نمی‌تواند فشردن کلید **G** را تشخیص دهد؛ فقط ماد سمت کلاینت این کار را می‌کند و NYTRIX ID وانمود نمی‌کند که می‌تواند. به‌جای آن یک پروتکل ساده روی کانال `nytrixid:main` ارائه می‌شود:

۱. ماد Fabric کلید G را تشخیص می‌دهد.
۲. ماد پیام `request_profile` یا `open_gui` را به سرور می‌فرستد.
۳. سرور مجوز و حریم خصوصی را بررسی می‌کند و `profile` (JSON) یا `error` برمی‌گرداند.
۴. ماد رابط گرافیکی خودش را نمایش می‌دهد و در صورت نیاز `set_color`، `set_symbol`، `set_badge`، `set_visibility`، `set_showcase` را می‌فرستد؛ سرور همه را دوباره اعتبارسنجی می‌کند.

جزئیات کامل فرمت پیام‌ها در بخش English همین فایل آمده است. خود ماد Fabric هنوز نوشته نشده است.

### محدودیت‌ها

* برد و باخت خودکار ثبت نمی‌شود (ماینکرفت چنین آماری ندارد).
* آمار «بلوک شکسته‌شده» از زمان نصب افزونه شمرده می‌شود و حالت کریتیو را نادیده می‌گیرد.
* دستورهای ادمین برای آمار و دستاورد فقط روی بازیکن آنلاین کار می‌کنند.
* فقط SQLite پیاده‌سازی شده است.
