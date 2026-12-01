# AutoMarket — №8 зертханалық жұмыс

Көлік сату хабарландыруларын басқару. Android Studio · Kotlin · SQLite · GitHub Actions.

> Бұл жоба — офлайн оқу прототипі. Барлық қолданба логикасы бір файлда: `app/src/main/java/kz/automarket/app/MainActivity.kt`. Интерфейс Kotlin кодымен жасалған, layout XML қажет емес. Gradle, манифест, тест және CI YAML файлдары Android/GitHub талаптарына сай бөлек орналасқан. Сервер, нақты онлайн сатып алу/төлем, авторизация жоқ. Үш бастапқы көлік — ойдан алынған үлгілер.

## 1. Android Studio-да іске қосу (Windows)

1. ZIP архивін толық ашыңыз (мысалы, `C:\Users\Admin\AndroidStudioProjects\AutoMarket`). Бұрынғы жобаға файлдарды араластырмаңыз.
2. Android Studio → SDK Manager → Android SDK Platform 36, Android SDK Build-Tools 35.0.0 және Platform-Tools орнатыңыз. Android Studio JBR немесе JDK 17–21 қолданыңыз.
3. Ашылған папкада PowerShell ашып, орындаңыз:

```powershell
powershell -ExecutionPolicy Bypass -File .\setup.ps1
```

Бұл ресми Gradle 8.11.1 дистрибутивін жүктеп, SHA256 тексеріп, `gradlew.bat`, `gradlew`, `gradle/wrapper/` файлдарын жасайды. Интернет қажет. Архивте wrapper JAR жоқ, себебі дайындау ортасы жүктей алмады. Егер JDK басқа жерде болса, `JAVA_HOME` айнымалысын алдын ала қойыңыз.

4. Android Studio → File → Open → `AutoMarket` папкасын таңдаңыз. Gradle Sync аяқталған соң `app` конфигурациясын таңдаңыз. Gradle JDK = Embedded JDK/JBR. USB debugging қосылған телефонды немесе Android 6.0+ эмуляторын таңдап, Run басыңыз. Телефонда RSA рұқсатын растаңыз.
5. Терминалдан да жинауға болады (Android Studio `local.properties` файлын өзі жасайды):

```powershell
.\gradlew.bat :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. Android Studio SDK жолы стандартты болса, USB арқылы:

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices
& $adb install -r '.\app\build\outputs\apk\debug\app-debug.apk'
```

`unauthorized` болса телефондағы рұқсатты растаңыз; `offline` болса USB-ді қайта қосып, `adb kill-server` және `adb start-server` орындаңыз. APK файлды телефонда тікелей ашып орнатуға да болады: Android Settings → Install unknown apps → APK ашқан қолданбаға уақытша рұқсат беріңіз, кейін өшіріңіз. AAB тікелей орнатылмайды.

## 2. GitHub-қа жүктеу

Git орнатылған болуы керек: https://git-scm.com/download/win. https://github.com/new сайтында **AutoMarket** атты жаңа public repository құрыңыз (README, .gitignore және license автоматты қоспаңыз). Public таңдау — зертханалық GitHub Releases және қолмен approval үшін; жеке деректер мен кілттерді жүктемеңіз.

PowerShell, жоба папкасында:

```powershell
git init -b main
git add .
git status
git commit -m "Initial AutoMarket Android project"
git remote add origin https://github.com/USERNAME/AutoMarket.git
git push -u origin main
```

`USERNAME` орнына GitHub логиніңізді қойыңыз. Алғашқы commit кезінде Git email/name сұраса, `git config --global user.name "Your Name"` және `git config --global user.email "your-email@example.com"` орнатыңыз. GitHub Credential Manager браузер арқылы кіруге мүмкіндік береді. Пароль/token-ді кодқа жазбаңыз.

**Actions → Android CI**: push және pull request кезінде APK, Android Lint, JUnit тесттері іске қосылады. Run нәтижесін ашып, Artifacts → AutoMarket-debug жүктеңіз. Тексеру есебі `android-ci-reports` ішінде.

## 3. Keystore және қолтаңба

Кілтті жоба папкасынан тыс жасаңыз. `keytool` JDK құрамында бар. Егер команда табылмаса, Android Studio JBR жолын көрсетіңіз.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
keytool -genkeypair -v -keystore "$env:USERPROFILE\automarket-upload.jks" -alias automarket -keyalg RSA -keysize 2048 -validity 10000 -storetype PKCS12
```

Парольді интерактивті енгізіңіз. GitHub → Settings → Secrets and variables → Actions → New repository secret:

| Атауы | Мәні |
|---|---|
| KEYSTORE_BASE64 | PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\automarket-upload.jks"))` нәтижесі |
| KEYSTORE_PASSWORD | Keystore паролі |
| KEY_ALIAS | automarket |
| KEY_PASSWORD | Кілт паролі (PKCS12 үшін әдетте keystore паролімен бірдей) |
| FIREBASE_JSON | Міндетті емес: Firebase google-services.json толық мәтіні |

Base64 — шифрлау емес; тек GitHub Secrets ішінде сақтаңыз. Кілт файлын және парольді commit жасамаңыз. Settings → Environments → `internal`, `production` құрыңыз. **production → Required reviewers** бөлімінде тексерушіні таңдап, ішкі релиз сыналған соң ғана Approve етіңіз. Бұл міндетті баптау; reviewer қойылмаса GitHub автоматты жариялауы мүмкін. Public repository қолдану жеңіл.

## 4. Нұсқа тегтері және Releases

Тегтерді тек кілттер мен approval бапталғаннан кейін бір-бірлеп жіберіңіз:

```powershell
git tag -a v0.1.0 -m "Initial beta"
git push origin v0.1.0
```

Internal prerelease дайын болған соң:

```powershell
git tag -a v1.0.0 -m "Stable release"
git push origin v1.0.0
```

Әр тег сол бастапқы кодты пайдаланады, бірақ CI `-PreleaseVersion` параметрімен нақты нұсқаның функцияларын және versionCode-ты өзгертеді (0.1.0 — сұрыптау жоқ, 1.0.0 — сұрыптау, 1.1.0 — бөлісу, 1.2.0 — debug/staging симуляциясы, 1.2.1 — симуляция жойылған). Бұл зертханалық нұсқаларды модельдеу тәсілі; тегтер әлі жасалған жоқ. Өндірістік жобада әр нұсқаға жеке commit жасаған дұрыс.

Actions → Signed release → internal job қолтаңбаланған APK/AAB және mapping.txt жасайды. GitHub Releases-та pre-release ашылады. Тесттен кейін production job-ты растаңыз. v0.1.0 және v1.2.0 production-ға жіберілмейді. `mapping.txt` тек Actions артефакті ретінде сақталады, оны жеке қауіпсіз мұрағатқа көшіріңіз. GitHub Releases — тапсырмада рұқсат етілген жариялау арнасы; бұл Google Play дүкені емес.

Қолмен қолтаңбаланған релиз жасау үшін PowerShell ортасында `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` орнатып (парольді қауіпсіз енгізіңіз), орындаңыз:

```powershell
.\gradlew.bat :app:assembleRelease :app:bundleRelease -PreleaseVersion=1.0.0
```

AAB: `app/build/outputs/bundle/release/app-release.aab`; APK: `app/build/outputs/apk/release/app-release.apk`. Қолтаңба айнымалылары жоқ болса релиз қолтаңбаланбайды. CI тек қолтаңбаланған релизді қабылдайды.

## 5. Қосымша материалдар

- [№8 барлық 15 тапсырмасы мен бақылау сұрақтары](docs/LAB8.md)
- [Дүкен карточкасы және Data Safety жобасы](docs/STORE.md)
- [Құпиялық саясаты](docs/PRIVACY.md)
- [Қолдау саясаты, SLA және үш үлгі өтініш](docs/SUPPORT.md)
- [Changelog](CHANGELOG.md)

**Тексеру шегі:** осы ортада Android SDK/Gradle және GitHub/Firebase аккаунты жоқ. Нақты Android жинағы, CI, релиз, Crashlytics оқиғалары, дүкен скриншоттары және жүктеу сілтемесі орындалған деп көрсетілмейді. Оларды жоғарыдағы қадамдармен орындап, `docs/LAB8.md` ішіндегі дәлелдерді толтыру қажет.
