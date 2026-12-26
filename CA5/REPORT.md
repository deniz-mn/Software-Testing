<div dir="rtl">

# گزارش تمرین پنجم آزمون نرم‌افزار: ScreenLog

محیط اجرا: Windows 11، ‏JDK 21.0.13.1 (Temurin)، ‏Node.js 24.16.0، ‏ArchUnit 1.5.1، ‏Jest 29.7.0، ‏Cypress 16.5.1

| بخش | دستور | نتیجهٔ نهایی |
|---|---|---|
| ArchUnit، قبل از اصلاح | `.\mvnw.cmd test` | ۴ تست، ۴ شکست |
| ArchUnit، بعد از اصلاح | `.\mvnw.cmd test` | ۴ تست، ۰ شکست |
| Jest، ‏React و Snapshot | `npm test` | ۴۳ تست و ۱ Snapshot، همه موفق |
| Cypress | `npm run test:e2e` | ۱ سناریو، موفق |

## بخش اول: آزمون معماری با ArchUnit

ArchUnit بایت‌کد کلاس‌های کامپایل‌شده را می‌خواند و وابستگی‌ها، نام‌ها، پکیج‌ها و Annotationها را بررسی می‌کند؛ برنامه را اجرا نمی‌کند. کلاس‌های تست با `DoNotIncludeTests` کنار گذاشته شده‌اند.

### چهار قانون و هدف آن‌ها

1. **معماری لایه‌ای** (`layeredArchitectureIsRespected`): ‏Controller فقط به Service و Domain، ‏Service فقط به Repository و Domain، و Repository فقط به Domain وابسته است. Domain به هیچ لایه‌ای وابسته نیست و هیچ لایه‌ای به Controller وابسته نیست. هدف این است که تغییر در نگهداری داده به لایهٔ وب سرایت نکند. با `consideringOnlyDependenciesInLayers` فقط وابستگی بین همین چهار لایه بررسی می‌شود، نه وابستگی به JDK و Spring.
2. **نام‌گذاری Repositoryها** (`repositoryClassesHaveConsistentNames`): نام هر کلاس پکیج `repository` باید به `Repository` ختم شود تا نقش کلاس از نامش معلوم باشد.
3. **محل Controllerها** (`mvcControllersLiveInTheControllerPackage`): هر کلاس دارای `@Controller` یا `@RestController` باید در `web.controller` باشد تا همهٔ نقاط ورود HTTP یک‌جا باشند.
4. **منع Field Injection در Service** (`servicesDoNotUseFieldInjection`): هیچ فیلدی در پکیج `service` نباید `@Autowired` داشته باشد. با Constructor Injection وابستگی‌ها آشکار و `final` می‌شوند و کلاس بدون Spring هم قابل ساختن و تست است.

### موارد نقض و اصلاح آن‌ها

| قانون | کلاس ناقض | مشکل | اصلاح |
|---|---|---|---|
| ۱ | `CatalogController` | فیلد، پارامتر سازنده و فراخوانی `findAll()` از `MediaTitleRepository`؛ یعنی دور زدن لایهٔ Service | متد `getCatalogSize()` به `CatalogService` اضافه شد و Controller از آن استفاده می‌کند؛ وابستگی به Repository حذف شد |
| ۲ | `InMemoryMediaTitleStore` | نام به `Store` ختم می‌شد | تغییر نام به `InMemoryMediaTitleRepository` |
| ۳ | `CatalogMetricsController` | کلاس `@RestController` در پکیج `service` بود | انتقال به `web.controller`؛ آدرس endpoint تغییر نکرد |
| ۴ | `FeaturedTitlesService` | فیلد `mediaTitleRepository` با `@Autowired` | حذف `@Autowired`، فیلد `final` و تزریق از سازنده |

بخشی از خروجی واقعی قبل از اصلاح:

</div>

```text
Method <...CatalogController.catalog(...)> calls method <...MediaTitleRepository.findAll()> in (CatalogController.java:38)
Class <...repository.InMemoryMediaTitleStore> does not have simple name ending with 'Repository'
Class <...service.CatalogMetricsController> does not reside in a package '..web.controller..'
Field <...service.FeaturedTitlesService.mediaTitleRepository> is annotated with @Autowired
Tests run: 4, Failures: 4, Errors: 0, Skipped: 0
```

<div dir="rtl">

بعد از اصلاح:

</div>

```text
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

<div dir="rtl">

### حفظ رفتار برنامه

نسخهٔ اصلی و نسخهٔ اصلاح‌شده هم‌زمان روی دو پورت اجرا و پاسخ GET یازده آدرس مقایسه شد: `/`، ‏`/catalog` (بدون جست‌وجو، با نتیجه، با فیلتر ژانر و بدون نتیجه)، ‏`/login`، ‏`/register`، ‏`/watchlist` بدون ورود، ‏`/api/titles/arrival`، ‏`/api/titles/missing` و `/api/internal/catalog-size`. کد وضعیت، مقصد redirect و محتوا یکسان بود. تنها تفاوت، نوع پایان خط (LF و CRLF) در شش صفحهٔ HTML بود که از تنظیم git در ویندوز می‌آید، نه از تغییر کد. جریان‌های POST را سناریوی Cypress روی نسخهٔ اصلاح‌شده پوشش می‌دهد.

## بخش دوم: آزمون با ابزارهای JavaScript

### چهار نوع تست

| نوع | ابزار | هدف |
|---|---|---|
| Unit | Jest | بررسی سریع یک تابع، جدا از سرور و مرورگر |
| Component | React Testing Library | بررسی رفتار فرم از دید کاربر |
| Snapshot | Jest و react-test-renderer | پیدا کردن تغییر ناخواسته در خروجی رندر |
| End-to-End | Cypress | بررسی جریان کامل در مرورگر با سرور واقعی |

### Unit Testing و Mocking

**`validation.test.js` (۲۴ تست):**

- ایمیل معتبر، نامعتبر، خالی و غیررشته‌ای؛
- فرم کامل و صحیح؛
- نام خالی یا فقط فاصله؛
- ایمیل نامعتبر؛
- مرز طول رمز عبور: ۷ کاراکتر رد و ۸ کاراکتر پذیرفته می‌شود؛
- چند خطای هم‌زمان؛
- ورودی `{}`، ‏`null`، ‏`undefined` و Object ناقص.

متن دقیق خطاها هم بررسی می‌شود، پس اگر خطای اشتباهی برگردد تست شکست می‌خورد.

**`title-api.test.js` (۱۱ تست):**

- آدرس و Header درست، یک بار فراخوانی `fetch` و برگرداندن پاسخ؛
- استفاده از `fetch` تزریق‌شده به‌جای نسخهٔ سراسری؛
- Encode شدن شناسه: `a/b c?d&é` به `a%2Fb%20c%3Fd%26%C3%A9`؛
- پیام مناسب برای پاسخ 404 و 500، و قطع شبکه؛
- رد شناسهٔ خالی یا نامعتبر، بدون ارسال درخواست.

**Mocking:** قبل از هر تست، `global.fetch` با `jest.fn()` جایگزین و بعد از آن برگردانده می‌شود. `mockResolvedValue` پاسخ سرور و `mockRejectedValue` قطع شبکه را شبیه‌سازی می‌کند. با `toHaveBeenCalledTimes` و `toHaveBeenCalledWith` تعداد و پارامترهای فراخوانی بررسی می‌شود. بنابراین تست‌ها به سرور و اینترنت نیاز ندارند.

### تست‌های React

`LoginForm.test.jsx` هفت تست دارد:

- نمایش فیلدهای Email و Password و دکمهٔ Log in؛
- تایپ در فیلدها و دیده شدن مقدار، بدون ثبت زودهنگام فرم؛
- فراخوانی `onSubmit` دقیقاً یک بار و با مقادیر درست، هم با کلیک و هم با Enter؛
- فراخوانی نشدن `onSubmit` وقتی هر دو فیلد، فقط ایمیل یا فقط رمز خالی است.

عناصر با `getByLabelText` و `getByRole` پیدا می‌شوند، یعنی همان چیزی که کاربر می‌بیند. `userEvent` تایپ و کلیک را با رویدادهایی نزدیک به مرورگر واقعی شبیه‌سازی می‌کند و `onSubmit` یک تابع Mock است.

### Snapshot

`LoginForm` با `react-test-renderer` رندر و با `toMatchSnapshot()` مقایسه می‌شود. در اجرای اول، خود Jest فایل `js-tests/react/__snapshots__/LoginForm.snapshot.test.jsx.snap` را ساخت (`1 snapshot written`). اجرای بعدی با `--ci` انجام شد که Snapshot جدید نمی‌نویسد، و خروجی مطابقت داشت (`1 passed`).

Snapshot تولیدشده:

</div>

```text
<form
  aria-label="Login form"
  onSubmit={[Function]}
>
  <label
    htmlFor="react-login-email"
  >
    Email
  </label>
  <input
    autoComplete="email"
    id="react-login-email"
    name="email"
    onChange={[Function]}
    type="email"
    value=""
  />
  <label
    htmlFor="react-login-password"
  >
    Password
  </label>
  <input
    autoComplete="current-password"
    id="react-login-password"
    name="password"
    onChange={[Function]}
    type="password"
    value=""
  />
  <button
    type="submit"
  >
    Log in
  </button>
</form>
```

<div dir="rtl">

اگر ساختار فرم عوض شود، تست شکست می‌خورد و تفاوت را نشان می‌دهد. اگر تغییر عمدی باشد، پس از بررسی تفاوت با `npm run test:react -- -u` به‌روزرسانی می‌شود. Snapshot فقط تغییر را نشان می‌دهد و درستی رفتار را ثابت نمی‌کند.

### جریان کاربر در Cypress

| مرحله | کار کاربر | موارد بررسی‌شده | نتیجه |
|---|---|---|---|
| ۱. ثبت‌نام | پر کردن فرم با ایمیل یکتا (زمان و عدد تصادفی) | انتقال به `/catalog`، پیام خوش‌آمد و نام کاربر | موفق |
| ۲. خروج و ورود | خروج، سپس ورود با همان اطلاعات | بسته بودن `/watchlist` پس از خروج؛ نمایش نام کاربر پس از ورود | موفق |
| ۳. جست‌وجو | جست‌وجوی `Arrival` | کم شدن کارت‌ها به فقط یک کارت، یعنی Arrival | موفق |
| ۴. Quick View | باز کردن جزئیات | پاسخ 200 از API؛ یکی بودن عنوان، ژانر، سال، مدت، خلاصه و کارگردان با پاسخ API | موفق |
| ۵. Watchlist | افزودن عنوان | پیام موفقیت، غیرفعال شدن دکمه، وجود عنوان در فهرست با وضعیت اولیهٔ `PLAN_TO_WATCH` | موفق |
| ۶. تغییر وضعیت | انتخاب `COMPLETED` و ذخیره | پیام موفقیت و باقی ماندن مقدار پس از بارگذاری دوبارهٔ صفحه | موفق |

در این تست `fetch` شبیه‌سازی نشده است؛ `cy.intercept` فقط درخواست واقعی را زیر نظر می‌گیرد. عناصر با `data-cy` انتخاب شده‌اند. سه بخش متن در پنجرهٔ جزئیات `data-cy` ندارند و با `id` ثابتشان انتخاب شده‌اند.

### هر تست چه زمانی شکست می‌خورد؟

- **Unit:** تغییر قواعد اعتبارسنجی یا متن خطا، آدرس API، حذف Encode یا بررسی نکردن وضعیت پاسخ.
- **React:** حذف برچسب یا دکمه، ثبت فرم خالی یا ارسال مقدار اشتباه به `onSubmit`.
- **Snapshot:** هر تغییر در ساختار یا ویژگی‌های خروجی، حتی تغییر درست و عمدی.
- **Cypress:** خطا در هر لایه (صفحه، JavaScript، ‏Controller، ‏Service یا نگهداری داده) یا روشن نبودن برنامه.

### خطاها و نکته‌های شناسایی‌شده

- **۴ نقض معماری** که در بخش اول شرح داده و برطرف شد.
- **احتمال `;jsessionid` در آدرس:** ‏Tomcat ممکن است در اولین redirect یک نشست جدید این پسوند را به آدرس اضافه کند. مقایسهٔ مسیر در تست Cypress این پسوند را نادیده می‌گیرد.
- **شناسهٔ فقط فاصله (اصلاح نشده):** ‏`fetchTitleDetails('   ')` رد نمی‌شود و درخواست ارسال می‌شود، چون کد فقط رشتهٔ خالی را بررسی می‌کند. شناسه‌ها در برنامه از خود سرور می‌آیند، پس این حالت در رابط کاربری پیش نمی‌آید و کد تغییر داده نشد.
- **هشدار Cypress:** در پایان اجرا پیام `The "clear data context" teardown step did not finish` چاپ شد. به گفتهٔ خود Cypress روی نتیجه اثری ندارد (کد خروج 0).

</div>
