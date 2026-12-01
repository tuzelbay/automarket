# Зертханалық жұмыс №8. Мобильді қосымшаларды жариялау және сүйемелдеу

Пән: Мобильді қосымшаларды әзірлеу технологиялары. Мақсат: релизге дайындау, қолтаңба, жариялау, автоматтандыру, мониторинг және қолдау циклін үйрену. Қосымша: AutoMarket, Kotlin, SQLite. Бір қолданбада 15 тапсырма. Төменде дайын конфигурация мен орындалуы қажет сыртқы тексерулер нақты ажыратылған.

## 1. Дайындық аудиті

- Кодта каталог, CRUD, іздеу, таңдау, сатылды белгісі, өтініштер, енгізуді тексеру жасалған. Android SDK-де жинау және функциялық тесттер әлі жүргізілмеген.
- Тест матрицасы: API 23, 30, 36; шағын экран, нақты телефон және эмулятор; бос/теріс баға, қате жыл, қайта ашқаннан кейін SQLite, таңдау, сату, жою. Әр тесттің нақты Pass/Fail нәтижесін орындаған соң жазу.
- INTERNET — Firebase үшін. ACTION_DIAL қоңырауды пайдаланушыға бастататындықтан CALL_PHONE қажет емес. SDK merged manifest-ін тексеру. Лицензиялар: Kotlin Apache-2.0, JUnit 4.13.2 EPL-1.0, Firebase Android SDK ашық компоненттері Apache-2.0; Google сервис шарттары және транзитивті тәуелділіктерді бөлек тексеру (`:app:dependencies`).
- `.gitignore` кілтті, JSON-ды және local.properties-ті жабады; кодта құпия пароль жоқ. Өндірісте тест crash батырмасы жоқ. Белгілі шектеулер: offline, фото/сервер/аккаунт жоқ. Дәлел: каталог және тест есебі скриншоттары — пайдаланушы қосады.

## 2. SemVer

MAJOR — үйлеспейтін өзгеріс, MINOR — кері үйлесімді функция, PATCH — кері үйлесімді ақау түзету. `versionCode = major*1000000 + minor*1000 + patch`.

| Тег | versionName | versionCode |
|---|---|---:|
| v0.1.0 | 0.1.0 | 1000 |
| v1.0.0 | 1.0.0 | 1000000 |
| v1.1.0 | 1.1.0 | 1001000 |
| v1.2.0 | 1.2.0 | 1002000 |
| v1.2.1 | 1.2.1 | 1002001 |

README-дегі командалармен тег жасаңыз; Actions-тегі релизді тіркеңіз.

## 3. Build variants

`app/build.gradle.kts`: debug (kz.automarket.app.debug, жасыл), staging (.staging, қызғылт сары), release (суффикссіз, көк). API_URL әртүрлі `example.invalid` адресі; офлайн қосымша бұл адрестерге сұраныс жібермейді. Нақты API жоқ. Қолтаңба environment variables арқылы. Build Variants терезесінің скриншоты.

## 4. R8 және APK көлемі

Release `isMinifyEnabled` және `isShrinkResources` қосылған. Бірдей конфигурация/қолтаңба мен нұсқада салыстырыңыз:

```powershell
.\gradlew.bat :app:assembleRelease -PnoMinify
Copy-Item (Get-ChildItem app/build/outputs/apk/release/*.apk | Select-Object -First 1).FullName .\before.apk
.\gradlew.bat :app:assembleRelease
Copy-Item (Get-ChildItem app/build/outputs/apk/release/*.apk | Select-Object -First 1).FullName .\after.apk
Get-Item before.apk,after.apk | Select-Object Name,Length
```

Өлшемдер: before ___ байт, after ___ байт. Үнемдеу = (before-after)/before*100%. Нақты мәндер әлі өлшенбеген. Қолтаңбаланған after APK-ны орнатып, каталог/CRUD тексеріңіз. `app/build/outputs/mapping/release/mapping.txt` жеке сақталады.

## 5. Қолтаңба

README → keystore. Upload key Play-ге AAB жүктеген авторды растауға арналған; app signing key арқылы Google Play пайдаланушы APK-ларын қолтаңбалайды. Upload key жоғалса Play Console арқылы reset сұралады; өзіңіз таратқан APK-ның signing key жоғалса сол package үшін жаңарту жасау қиын/мүмкін емес. Кілт екі шифрланған сақтау орнында сақталады. Құпия мәндерді скриншотқа шығармаңыз.

## 6. APK және AAB

APK — құрылғыға орнатылатын пакет. AAB — дүкенге жүктелетін bundle, Google Play қажетті split APK жинайды. README командалары бойынша екеуін жасаңыз, орнатуды тексеріңіз. Дәлел: APK/AAB файлдары, телефондағы Run және каталог скриншоты.

## 7. Жариялау

Таңдалған арна — GitHub Releases. README бойынша репозиторий, Secrets, environments, тегтер және Actions. Pre-release → тексеру → production approval. GitHub автоматты review-ді Google Play тексеруімен шатастырмаңыз. Дәлел: Actions build, pre-release, approval, жарияланған Release беті. Repository URL: толтырылады. Release URL: толтырылады. Нақты жариялау әзірше жасалмаған.

## 8. Карточка мен құжаттар

STORE.md, PRIVACY.md, icon-512.png (512×512), feature-1024x500.png дайын. Төрт нақты экран скриншоты, жас рейтингі сауалнамасы, Data Safety және жарияланған саясат URL-і — аккаунт/құрылғыда аяқталады. Саясатқа әзірлеушінің байланысын қосыңыз.

## 9. CHANGELOG

CHANGELOG.md — Keep a Changelog, STORE.md — қазақша және орысша «Не жаңалық?» мәтіні. Нұсқа шыққан соң күні мен нақты өзгерістерін толтырыңыз.

## 10. CI

`.github/workflows/ci.yml` әр push және PR үшін Gradle assembleDebug, Android Lint (Kotlin/Android кодының статикалық талдауы), JUnit жеті тесті, APK және есеп артефактілері. Тапсырма мысал ретінде ktlint/detekt ұсынады; мұнда Android Lint қолданылды. Арнайы Kotlin стиль линтері қосылмаған. Actions нәтижесі әлі орындалмаған.

## 11. CD

`.github/workflows/release.yml` v* тегінен signed APK/AAB және mapping құрып, GitHub pre-release-ке жүктейді, production environment approval-дан соң stable етеді. Құпиялар CI Secrets-те. Google Play керек болса Play Console-да қолданбаны алғаш құрып, Play App Signing қосыңыз, алғашқы AAB/декларацияларды қолмен аяқтаңыз; қызмет аккаунтына тиісті рұқсат беріңіз. `PLAY_SERVICE_ACCOUNT_JSON` secret және `play-internal`, `play-production` (required reviewers) environments орнатыңыз. `.github/workflows/play.yml` — Fastlane арқылы қолмен шақырылатын қосымша internal → production promotion. Автоматты Play CD үшін repository variable `ENABLE_PLAY_CD=true` орнатыңыз (төмендегі workflow шақыруы). Алғашқы өндірістік жариялау кезеңдік таратуға жол бермесе, бастапқы релизді консоль ережесімен аяқтап, келесі жаңартуға staged rollout қолданыңыз. Нақты Play Console мен service account жоқ, интеграция сыналмаған.

## 12. Staged rollout

1% → 10% → 50% → 100% — әсер ауқымын біртіндеп арттыру; closed testing — арнайы пайдаланушылар; immediate — бәріне бірден. GitHub Releases-та пайыздық rollout жоқ, pre-release арқылы ерікті тест жасалады. Google Play-де кейінгі релизге Release → Production → rollout пайызын орнатыңыз. Ұсынылған тоқтату критерийлері: crash-free users <99%, ANR >0.5%, рейтинг 0.3 балға төмендесе немесе P0 ақауы. Әр кезең кемінде бір күн және жеткілікті үлгі болған соң қаралады. Бұл жобаның өз критерийлері; нақты rollout жоқ.

## 13. Firebase мониторинг

Firebase Console → Add project → Android apps: kz.automarket.app, kz.automarket.app.debug, kz.automarket.app.staging; барлығына сәйкес бір google-services.json алып app/ папкасына қойыңыз (әр variant үшін бөлек конфигурация да қолдануға болады, бірақ берілген код бір жалпы JSON күтеді). Analytics қосыңыз. Gradle Sync, debug немесе staging Run. Қолдау → Аналитика қосу → Crashlytics тесті. Қайта ашып, Firebase Console Crashlytics оқиғасын және Analytics DebugView тексеріңіз. Release mapping plugin арқылы upload етіледі (Firebase конфигурациясы бар кезде); нақты stack trace-ті mapping арқылы retrace жасау. Crashlytics alerts: new fatal issue және velocity alert қосу. Crash-free users <99% — қосымша мониторинг критерийі, стандартты alert түрі ретінде кепілденбейді. Play Android Vitals-та ANR және startup көрсеткіштерін қараңыз. Firebase жобасы, тест crash және alert дәлелдері әлі жоқ.

## 14. Нұсқаларды жаңарту, hotfix және rollback

1.1.0 — каталогты мәтін ретінде бөлісу (телефонсыз). `git tag -a v1.1.0 -m "Share catalog"; git push origin v1.1.0`. 1.2.0 — қауіпсіз тест симуляциясы ғана, production-ға жол берілмейді. `.\gradlew.bat :app:assembleStaging -PreleaseVersion=1.2.0` арқылы staging APK жасап, Қолдау → ақауды модельдеу түймесін басыңыз. 1.2.1 — сол түйме жоқ. `:app:assembleStaging -PreleaseVersion=1.2.1` арқылы тексеріңіз. Тегтерді жеке жіберіңіз. versionCode артады. Дүкен пайдаланушының орнатылған жоғары versionCode-ын автоматты төмендетпейді; rollback орнына rollout тоқтату, feature flags, Remote Config немесе жоғары versionCode hotfix қолданылады. Бұл жобада Remote Config және in-app updates тек ұсыныс ретінде сипатталған, қосылмаған. Қалпына келтіру уақыты: қате табылған нақты уақыт ___, hotfix тексерілген уақыт ___, айырмасы ___. Ойдан уақыт көрсетілмейді.

## 15. Кері байланыс және сүйемелдеу

SUPPORT.md — үш өтініш үлгісі, екі тест жауап, SLA, minSdk/targetSdk, LTS/EOL, резервтік көшіру және инцидент жоспары. `.github/ISSUE_TEMPLATE/` — bug/feature/question формалары. GitHub Issues → New issue арқылы үш нақты өтініш жасап, label, priority, жауап, status қойыңыз. Қолданбадағы feedback тек жергілікті сақталады. Дүкен пікірі жоқ болғандықтан жауап үлгілері дайындалған, жарияланбаған.

## Бақылау сұрақтары

1. CI (Continuous Integration) — commit сайын кодты жинау, тексеру және тестілеу. CD (Continuous Delivery/Deployment) — дайын релизді таратуға әзірлеу/жариялау.
2. SemVer — өзгерістің түрін көрсететін MAJOR.MINOR.PATCH. versionName пайдаланушыға көрінеді; versionCode — Android жаңарту тәртібін анықтайтын өсетін бүтін сан.
3. Қолтаңба — қосымша авторын және пакет тұтастығын растау; mapping — R8 өзгерткен атаулардан бастапқы stack trace-ті қалпына келтіру.
4. Staged rollout — релизді біртіндеп тарату; hotfix — сыни ақауды шұғыл түзететін нұсқа.
5. Дүкендер жоғары versionCode орнатылған құрылғыға төмен versionCode-ты әдетте жаңарту ретінде қабылдамайды. Таратуды тоқтату, функцияны өшіру, жаңа жоғары code-ты hotfix қолдану керек.
6. Рұқсаттар нақты функцияға қажет және минималды болуға тиіс. Құпиялық саясаты, деректердің жиналуы/берілуі көрсетілген Data Safety, жас рейтингі, дүкен карточкасы және тиісті декларациялар қажет. Нақты талаптар тарату арнасына тәуелді.

## Қорытынды

AutoMarket бағдарламасының бір файлдағы негізгі коды, SQLite дерекқоры, Android құрастыру конфигурациясы және CI/CD материалдары дайындалды. Дайындау ортасында Gradle/SDK және сыртқы аккаунттар болмағандықтан нақты құрастыру, дүкенде тексеру, Crashlytics және жариялау нәтижесі алынбады. Жинау кезіндегі қате, түзету, нақты өлшем және скриншоттар пайдаланушы іске қосқаннан кейін есепке енгізіледі. Дәлелдерді ойдан жасауға болмайды.
