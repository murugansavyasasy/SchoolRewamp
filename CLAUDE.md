# SchoolChimes (School Messenger) — Android

Kotlin Android app, package `com.vs.schoolmessenger` (minSdk 24). Two sides: **School** (staff) and **Parent**.
Build/verify with: `./gradlew :app:compileDefaultFlavorDebugKotlin` (if it runs out of memory, add
`"-Dorg.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g" "-Pkotlin.daemon.jvmargs=-Xmx4g"`).
Unit tests: `./gradlew :app:testDefaultFlavorDebugUnitTest --tests "<class>"` (JUnit 4, `app/src/test`).

## Adding an API call (always these 4 places + the screen)
1. `Repository/APIMethods.kt` — `const val` endpoint path (e.g. `"admin/api/student-one-view-report/profile"`).
2. `Repository/ApiInterfaces.kt` — Retrofit fun: `@Header(APIKeyNames.Authorization) token: String` + `@Query`s.
   A nullable `@Query` value is **omitted** when null (use for optional params).
3. `Repository/SchoolServices/SchoolServicesTwo.kt` — `MutableLiveData` field (initialised in `init`) + a fun that
   enqueues the call and posts the body (200 + body → value, else null).
4. `Repository/App.kt` (AndroidViewModel) — LiveData field + wrapper fun that first sets the base URL:
   `RestClient.changeApiBaseUrl(SharedPreference.getBaseUrl(activity)!!)` or `getReportingUrl(activity)!!`.
5. Screen: `appViewModel = ViewModelProvider(this)[App::class.java]; appViewModel!!.init()`, observe the LiveData,
   `Constant.showLoading(this)` / `Constant.hideLoading(this)`.

## Session / SharedPreference (`Utils/SharedPreference.kt`)
- Access token: `SharedPreference.getStaffDetails(this)?.access_token` (sent raw in `Authorization`, no "Bearer").
- `getUserDetails`, `getChildDetails` (parent side), `getStaffDetails` (school side).
- `getCountryId(context)` (Int, default 0), `getBaseUrl(context)`, `getReportingUrl(context)`.
- Academic years: `Constant.isAcademicYearList` (from `comm/api/recipient/get-academic-year-list`, current year first).

## Screens / toolbar
- Activities extend `BaseActivity<VB>` (ViewBinding) and set up in `setupViews()`.
- Detail screens include `@layout/school_side_tool_bar` with id `toolbarLayout` and call
  `isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)`.
  Title `toolbarLayout.lblParentToolBar`, subtitle `toolbarLayout.lblSchoolName`, back `toolbarLayout.imgBack`.
  `isToolBarPrimarySchool` looks up `R.id.toolbarLayout` and `R.id.rytHeader` — any custom toolbar must keep both ids.
- Edge-to-edge (every screen, both sides):
  - Status bar and bottom navigation bar are always the same colour, and their icons the same light/dark.
    `Utils/ScNavBar.kt` `matchNavBarToStatusBar(mainView, statusBarBg)` paints the root's bottom inset with the
    status bar view's colour; it is already called inside the BaseActivity bar helpers (`isToolBarPrimarySchool`,
    `isToolBarPrimaryParent`, `isPrioritySelection`, `isToolBarPrimaryTheme1`, `isToolBarPrimaryThemePassword`,
    `classtesttool`). A screen with its own insets handling must call it too. Never colour the nav bar separately.
  - Redesigned (light header via `applyScLightHeader`) screens: the `toolbarLayout` `<include>` must set
    `android:layout_width="0dp"` + `android:layout_height="wrap_content"`, otherwise its constraints are ignored
    and the header slides under the status bar.
  - Centred text in a button: `SC.Text` sets `textAlignment=viewStart`, so add `android:textAlignment="center"`;
    don't combine a RelativeLayout `minHeight` + `gravity="center"` with a `centerInParent` child (text drops).
  - Check on the emulator with both gesture and 3-button navigation.
- Common file viewer: `Constant.commonFileList.clear(); add(CommonFileData(type, path)); Constant.selectedFileIndex = 0;`
  start `CommonScreens/FilesViewActivity`. Types are exact upper-case names (`Constant.PDF`, `Constant.IMAGE`, ...).

## Working rules (from the project owner)
- Only write/update this CLAUDE.md when explicitly asked ("save claude.md").
- Never hardcode or assume request values — chain them from earlier API responses / previous screen / SharedPreference,
  and comment where each value comes from.
- Money: show API-formatted amounts exactly as sent (different currency symbols per country). Never add signs
  (e.g. no "−" on discount amounts) unless a design explicitly shows it. When a derived value is unavoidable
  (totals, %, chart), use `OneViewMoneySum` (exact BigDecimal, any currency format) and hide the value rather
  than show a wrong one.
- Do not change shared/common code (e.g. `NewAcademicYearAdapter`, `school_side_tool_bar`, `FilesViewActivity`,
  CertificateRequest flow, `APIKeyNames`); handle things separately inside the feature.
- Every new string goes into all 5 locales: `values`, `values-ar`, `values-hi`, `values-ta-rIN`, `values-th`.
- RTL (Arabic): directional icons use `android:autoMirrored="true"` (like `arrow_left_white`); text uses
  `android:textAlignment="viewStart"`. No code-based flipping.
- Ask/confirm before larger UI changes when the user says "show me first".

## Student One View report (`School/StudentReport/StudentOneViewReport/`)
Opened from the student card in `School/StudentReport/StudentReport.kt` (`onClickStudentFee`).
- Packages: `Reports/` (detail activities), `Adapter/<Area>/`, `Model/<Area>/`, `Utils/`, `Chart/`, `Listener/`.
- All 16 APIs: **reporting URL** (`App.useOneViewReportingUrl`), paths `admin/api/student-one-view-report/...`,
  access token header. Swagger: `https://apiv8.schoolchimes.net/admin/api-docs/` (tag "Student One View Report").
- Request params (exactly as in Swagger):
  - `student_id`, `academic_year_id`: from StudentReport (the year picked there; the One View year dropdown is hidden).
  - `is_older_details`, `fee_category_id`: from `get-student-report` (`StudentReportData`), passed via
    `OneViewOptionalParams` (`putInto` / `fromIntent`), sent as received.
  - `country_id`: `SharedPreference.getCountryId` on fee-summary, fee-details, receipts, online-payments,
    discounts, transport, hostel. Receipts `fee_category`: chip codes 1 school / 2 transport / 3 hostel, All = omitted.
  - No `student_type` on fee-summary / fee-details.
- UI helpers: `OneViewEmptyState` (whole-page `layout_one_view_empty_page` vs section card
  `layout_one_view_empty_state`, each call passes its own icon), `OneViewFeeBar` (paid/pending/discount split),
  `OneViewMoneySum` (+ `Money.format/formatWhole/formatCompact`), `OneViewFileType` (file type → viewer, default PDF),
  `OneViewSnapScrollView` (fee card carousel), `OneViewFeeCardBinder` (fee card; collapsible payment history +
  `carry_over_fee`; returns a collapse action used when the carousel moves).
- Fee screen loads each tab's 2 APIs once, lazily (Fee details: fee-details + discounts; Payments: receipts +
  online-payments); re-tapping a tab makes no call.
- Empty data: show the API `message` where one is sent (e.g. Well-being incidents), otherwise the default text.
