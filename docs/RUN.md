# VideoMaker: server और वेबऐप कैसे चलाएँ

सब कुछ `/Volumes/MyExternalDrive/projects/VideoMaker` में है। नीचे के सारे commands इसी folder से चलाओ।

## 1. हिस्से, एक नज़र में

| हिस्सा | क्या है | कहाँ |
|---|---|---|
| **Local server** | user के Mac पर चलता है, स्क्रिप्टें चलाता है (127.0.0.1) | `server/` |
| **Desktop ऐप** | UI, अपने भीतर local server चलाता है | `app/desktopApp` |
| **Cloud server** | Tools, models, keywords, खाते और API कुंजियाँ | `cloud/` |
| **वेबऐप (React)** | Home, Login, Signup, Forgot/Reset password, Account (डिवाइस हटाना, पासवर्ड बदलना), मालिक का `/admin`; cloud server ही इसे परोसता है | `cloud/web-app/` |
| **PostgreSQL** | users, API कुंजियाँ, login sessions | `DATABASE_URL` से |

## 2. Cloud server (और उसके साथ वेबऐप)

### सबसे आसान (database के बिना, सिर्फ़ परीक्षण)
```bash
CLOUD_DATA=./cloud-data CLOUD_ADMIN_TOKEN=कोई-लंबा-गुप्त-शब्द ./gradlew :cloud:run
```
- वेबऐप: <http://localhost:8090/>
- इस रूप में users और कुंजियाँ `cloud-data/*.json` में रहती हैं और login sessions memory में। Server दोबारा चलाने पर सबको फिर login करना पड़ेगा। **असली users के लिए PostgreSQL इस्तेमाल करो।**

### PostgreSQL के साथ (असली उपयोग)
1. Database बनाओ (अपनी मशीन पर Homebrew का PostgreSQL 16):
   ```bash
   export LC_ALL=en_US.UTF-8
   /opt/homebrew/opt/postgresql@16/bin/initdb -D ~/vm-pg/data -U vm --auth=scram-sha-256 --pwprompt -E UTF8
   /opt/homebrew/opt/postgresql@16/bin/pg_ctl -D ~/vm-pg/data -o "-p 5432 -c listen_addresses=127.0.0.1" -l ~/vm-pg/pg.log start
   /opt/homebrew/opt/postgresql@16/bin/createdb -h 127.0.0.1 -U vm videomaker
   ```
   (असली server पर किसी managed PostgreSQL का पता ही दे दो।)
2. Server चलाओ:
   ```bash
   DATABASE_URL=jdbc:postgresql://127.0.0.1:5432/videomaker \
   DATABASE_USER=vm DATABASE_PASSWORD=आपका-पासवर्ड \
   CLOUD_DATA=./cloud-data CLOUD_ADMIN_TOKEN=कोई-लंबा-गुप्त-शब्द \
   ./gradlew :cloud:run
   ```
   Table पहली बार अपने-आप बन जाती हैं। बंद करने पर भी users, कुंजियाँ और login बने रहते हैं।

### `.env` फ़ाइल (हर बार export न करना पड़े)
```bash
cp cloud/.env.example cloud/.env      # फिर उसमें अपनी values भरो (DATABASE_USER, DATABASE_PASSWORD, CLOUD_ADMIN_TOKEN ...)
chmod 600 cloud/.env                   # पासवर्ड है: सिर्फ़ आप पढ़ सको
./gradlew :cloud:run
```
- फ़ाइल इस क्रम में ढूँढी जाती है: `CLOUD_ENV_FILE`, `./.env`, `./cloud/.env`।
- असली environment variable `.env` से ऊपर रहता है।
- `.env` केवल server शुरू होने पर पढ़ी जाती है, tests में कभी नहीं।
- `.env` `.gitignore` में है। इसे कभी git में न डालो। फ़ाइल सबके पढ़ने लायक हो तो server चेतावनी देता है।
- Format: `KEY=value`, `#` से टिप्पणी, मान में स्पेस हो तो `"..."` में लिखो।

### Cloud के environment variables
| नाम | काम |
|---|---|
| `PORT` | पोर्ट (डिफ़ॉल्ट 8090) |
| `CLOUD_DATA` | Tools, models, keywords वाला folder (डिफ़ॉल्ट `./cloud-data`) |
| `CLOUD_ADMIN_TOKEN` | admin के काम (कुंजी बनाना/रद्द करना)। सेट न हो तो admin रास्ते बंद |
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` | PostgreSQL |
| `CLOUD_COOKIE_SECURE=true` | HTTPS के पीछे चलाते वक़्त ज़रूर |
| `CLOUD_MIRROR=false` | शुरू होते वक़्त models की backup जाँच बंद |
| `CLOUD_API_KEYS` | (वैकल्पिक) कुंजियों की स्थिर सूची, कॉमा से |

### Tools और models cloud में रखना
```bash
# सबके लिए एक जैसी फ़ाइलें + models.json (+ models की backup copy)
PUBLISH_MODELS=1 cloud/publish-tools.sh /Volumes/MyExternalDrive/VideoEditor/Tools cloud-data
# कीमती स्क्रिप्टें compile करके (Mac की chip के हिसाब से; Python 3.11 + Nuitka वाला Python चाहिए)
NUITKA_PY=/रास्ता/python3.11 cloud/compile-tools.sh /Volumes/MyExternalDrive/VideoEditor/Tools cloud-data
```
- Models ऐप पहले अपने **मूल source** से उतारता है (sha256 मिलाकर), चल न पाए तो इसी cloud की copy से। `cloud/models.json` में उनके पते और पक्के sha256 हैं।
- Cloud server चलते ही उन models की backup जाँचता है और कमी हो तो मूल source से भर लेता है।

### API कुंजी कैसे मिलती है
- User वेबऐप पर सिर्फ़ **Sign up** करता है। कुंजी उसे कहीं नहीं दिखती: ऐप में login करते ही हर डिवाइस अपनी कुंजी खुद ले लेता है (नीचे "API कुंजी: user को कभी नहीं दिखती")।
- Admin के लिए: `POST /v1/admin/keys` (header `X-Admin-Token`), `GET /v1/admin/keys`, `DELETE /v1/admin/keys/{id}`।

## 3. वेबऐप पर काम करना (React)
```bash
cd cloud/web-app
npm install            # पहली बार
npm run dev -- --host  # विकास के लिए (http://localhost:5173); /api और /v1 अपने-आप cloud (8090) पर जाते हैं
npm run build          # तैयार रूप cloud/src/main/resources/web में; cloud server वहीं से परोसता है
```
`npm run dev` के साथ cloud server भी चलता रहे।

## 4. वेबऐप को असली फ़ोन पर खोलना

**ज़रूरी:** फ़ोन और Mac **एक ही Wi-Fi** पर हों।

1. Mac का पता निकालो:
   ```bash
   ipconfig getifaddr en0
   ```
   (Wi-Fi न हो तो `en1`।) मान लो जवाब `192.168.1.12` है।
2. Cloud server चलाओ (वह सबके लिए खुला, `0.0.0.0`, चलता है)।
3. फ़ोन के browser में खोलो: `http://192.168.1.12:8090/`
4. Mac पर firewall का सवाल आए तो Java को आने वाले कनेक्शन की इजाज़त दो।

**ध्यान रखो:**
- यह `http` है, इसलिए Copy बटन का फ़ोन पर वैकल्पिक तरीका इस्तेमाल होता है। फिर भी कॉपी न हो तो कुंजी को देर तक दबाकर चुनो।
- खाली जवाब या खुले ही नहीं: IP गलत है, या फ़ोन "Guest Wi-Fi" पर है (वहाँ से Mac नहीं दिखते)।
- अलग नेटवर्क (मोबाइल डेटा) से खोलना हो तो HTTPS वाला tunnel या असली server चाहिए। तब `CLOUD_COOKIE_SECURE=true` रखो।
- `npm run dev -- --host` से बनी विकास वाली साइट भी इसी तरह `http://192.168.1.12:5173/` पर खुलती है।

## 5. Local server और desktop ऐप
```bash
./gradlew :app:desktopApp:run     # desktop ऐप (अपना server भीतर चलाता है)
./gradlew :server:run             # सिर्फ़ local server (PORT=8080, VIDEOMAKER_HOST=127.0.0.1 रखो)
```
User के Mac पर सब कुछ `~/Library/Application Support/VideoMaker` (निजी) और `~/Movies/VideoMaker` (कामकाजी folder) में रहता है।
| नाम | काम |
|---|---|
| `VIDEOMAKER_HOME` | निजी folder (Tools, settings) |
| `VIDEOMAKER_ROOT` | कामकाजी folder |
| `PORT`, `VIDEOMAKER_HOST`, `VIDEOMAKER_TOKEN` | पोर्ट, पता, वैकल्पिक टोकन |

ऐप के **Setup** में cloud का पता और API कुंजी डालो; वह Tools और models खुद उतार लेगा (CLIP वैकल्पिक, लगभग 1.4 GB)।

## 6. Tests चलाना
```bash
./gradlew :server:test :cloud:test :app:shared:jvmTest
# असली PostgreSQL पर database वाले tests भी:
TEST_DATABASE_URL=jdbc:postgresql://127.0.0.1:5432/videomaker_test TEST_DATABASE_USER=vm TEST_DATABASE_PASSWORD=... ./gradlew :cloud:test
```
`TEST_DATABASE_URL` न दो तो database वाले tests अपने-आप छूट जाते हैं। (उनमें `TRUNCATE` चलती है, इसलिए असली database पर कभी न चलाओ।)

## 7. सुरक्षा, Admin और Notifications

### Admin token क्या है?
`CLOUD_ADMIN_TOKEN` एक गुप्त शब्द है जो सिर्फ़ cloud server के `.env` में रहता है। यह मालिक की "स्क्रिप्ट वाली चाबी" है: `X-Admin-Token` header के साथ भेजने पर `/v1/admin/keys` (कुंजी बनाना/देखना/रद्द करना) और `/v1/keywords/suggestions` चलते हैं। यह user की API कुंजी (`vm_…`) से अलग है। `.env` में न हो तो ये admin routes बंद रहते हैं। Browser वाला admin login इससे अलग है (नीचे)।

### Admin वेब login (प्लेटफ़ॉर्म का मालिक)
`cloud/.env` में तीन चीज़ें:

| चर | मतलब |
|---|---|
| `CLOUD_ADMIN_EMAIL`, `CLOUD_ADMIN_PASSWORD` | मालिक का अलग खाता (पासवर्ड कम से कम 12 अक्षर; छोटा हो तो admin बंद रहता है) |
| `CLOUD_SESSION_SECRET` | admin cookie पर हस्ताक्षर की कुंजी (कम से कम 16 अक्षर; न दो तो हर restart पर नया, यानी logout) |

- पता: `http://<server>/admin/login`। Normal signup से कोई admin नहीं बन सकता (email की पुष्टि नहीं होती, इसलिए "इस email वाला admin" नियम असुरक्षित होता)।
- Cookie 8 घंटे की, `HttpOnly`, `SameSite=Strict`; बदलाव वाले हर call में CSRF और same-origin जाँच; login पर 5 कोशिश/10 मिनट की सीमा।
- डैशबोर्ड: कुल users, कुंजी वाले, नए (7 दिन), सक्रिय (7/30 दिन), ऐप installs, चले काम, डाउनलोड; users की सूची (खोज + पन्ने), हर user की आख़िरी बार/platform/ऐप version/काम/डेटा, कुंजी रद्द करना।
- Notification: सबको, या किसी एक user को (उसका email डालो)। ऐप का local server cloud से **WebSocket** (`/v1/notifications/ws`) जोड़कर रखता है, इसलिए संदेश ~1 सेकंड में पहुँचता है और ऐप उसे हर 5 सेकंड local server से उठाता है। कनेक्शन टूटे तो 5 सेकंड में फिर जुड़ता है और बीच की छूटी notifications HTTP से उठा लेता है; जुड़ न पाए तो हर मिनट HTTP poll (बैकअप)। एक कुंजी के अधिकतम 5 कनेक्शन। Proxy के पीछे WebSocket upgrade और लंबा idle timeout चालू रखो।
- **सीमा:** ऐप बंद हो तो Android पर notification तुरंत नहीं पहुँचती (उसके लिए Firebase Cloud Messaging चाहिए, जो अभी नहीं जोड़ा)। ऐप खुलते ही आ जाती है (WebSocket भी प्रोसेस ज़िंदा रहने तक ही चलता है)।

### उपयोग की गिनती (क्या जाता है)
ऐप हर ~10 मिनट में cloud को सिर्फ़ यह भेजता है: गुमनाम install id, platform, ऐप version, और "कौन सी स्क्रिप्ट कितनी बार चली" की गिनती। **वीडियो, टेक्स्ट, फ़ाइल या folder का नाम कभी नहीं।** Settings में "उपयोग की गिनती भेजो" स्विच से बंद किया जा सकता है (डिफ़ॉल्ट चालू; वेबसाइट की privacy जानकारी में यह बताना ज़रूरी है)।

### नए `.env` चर
| चर | मतलब |
|---|---|
| `CLOUD_PUBLIC_URL` | cloud का असली `https://` पता: पासवर्ड-रीसेट ईमेल का लिंक इसी से बनता है |
| `MAIL_PROVIDER` | ईमेल सेवा (`gmail`, `outlook`, `smtp`, `webhook`, `log`...) — ऊपर की तालिका; खाली = ईमेल बंद |
| `MAIL_FROM`, `MAIL_FROM_NAME`, `MAIL_SMTP_HOST/PORT/SECURITY/USER/PASSWORD`, `MAIL_WEBHOOK_URL/TOKEN` | ईमेल के विवरण (ऊपर देखो) |
| `CLOUD_MAX_DEVICES` | एक खाते के ज़्यादा से ज़्यादा चालू डिवाइस (डिफ़ॉल्ट 5) |
| `CLOUD_SIGNING_KEY` | manifest/keywords पर Ed25519 हस्ताक्षर की **निजी** कुंजी। `cloud/gen-signing-key.sh` बनाता है और सार्वजनिक कुंजी `server/src/main/resources/trusted_pubkey.txt` में लिखता है। **इसे सुरक्षित backup में रखो: खो गई तो पहले से installed ऐप नया manifest नहीं मानेंगे।** |
| `CLOUD_TRUST_PROXY=true` | nginx/Cloudflare के पीछे चलाते समय ही (तब `X-Forwarded-For` से असली IP लिया जाता है); सीधे internet पर `false` रखो |
| `CLOUD_DAILY_DOWNLOAD_BYTES` | एक user/कुंजी रोज़ कितने bytes उतार सकती है (डिफ़ॉल्ट 6 GB, `0` = सीमा नहीं); पार करने पर 429 |
| `CLOUD_COOKIE_SECURE=true` | HTTPS के पीछे; तब HSTS भी जाता है |

ऐप की तरफ़: `VIDEOMAKER_TRUSTED_PUBKEY` (दूसरी कुंजी आज़माने के लिए), `VIDEOMAKER_ALLOW_INSECURE=1` (सिर्फ़ परीक्षण: बिना https के cloud), `VIDEOMAKER_ALLOWED_ORIGINS` (local server को किन web origins से बुलाया जा सकता है; डिफ़ॉल्ट कोई नहीं), `VIDEOMAKER_TOKEN` (local server का token; desktop ऐप हर बार नया बनाता है)।

### Local server कैसे सुरक्षित है
हर request में `X-Token` ज़रूरी; `Origin` और `Host` जाँचे जाते हैं (कोई वेबसाइट या DNS-rebinding से नहीं बुला सकती); desktop ऐप हर बार नया random loopback port लेता है। API कुंजी macOS **Keychain** में रहती है (`config.json` में नहीं); पुरानी config में पड़ी कुंजी पहली बार में Keychain में चली जाती है। Mac के अलावा दूसरे OS पर `.secrets` फ़ाइल (अनुमति 600)।

### Apple signing और notarization
बिना Apple Developer खाते के DMG पर "unidentified developer" चेतावनी आएगी। खाता (US$99/वर्ष) होने पर:
```bash
export APPLE_SIGN_IDENTITY="Developer ID Application: आपका नाम (TEAMID)"
export APPLE_ID=आपका-apple-id APPLE_APP_PASSWORD=app-specific-password APPLE_TEAM_ID=TEAMID
./gradlew :app:desktopApp:notarizeDmg
```
env न हों तो बिना हस्ताक्षर का DMG बनता है। (यह रास्ता मेरे पास Apple खाता न होने से जाँचा नहीं गया।)

### जो अभी नहीं है
- Intel Mac के लिए compile किए Tools (`tools-x86_64`): Intel मशीन नहीं है।
- Email पुष्टि और password भूलने पर reset: इसके लिए email सेवा (SMTP) चाहिए।
- Database का backup: बाद में (तय हुआ था)।
- LAION CLIP model की licence की जाँच; Android ऐप में server का पता/token वाली पूरी वायरिंग।

### Server पर local server चलाना: सारे env चर
पहले असली environment variable देखा जाता है, न हो तो `.env` फ़ाइल (`VIDEOMAKER_ENV_FILE`, फिर `./.env`, फिर `./server/.env`)। यह सिर्फ़ standalone server में पढ़ी जाती है (desktop ऐप और tests में नहीं)। नमूना: `server/.env.example`; फ़ाइल पर `chmod 600` रखो (चेतावनी आती है)।

| चर | कहाँ/कैसे इस्तेमाल होता है | डिफ़ॉल्ट |
|---|---|---|
| `VIDEOMAKER_TOKEN` | हर request में `X-Token` header (सिर्फ़ `/file` और `/thumb` के GET में `?token=` भी, video preview के लिए)। खाली हो तो server खुद बनाकर छापता है। Desktop ऐप हर बार नया बनाता है | हर बार नया |
| `VIDEOMAKER_HOST` | किस address पर सुने। `127.0.0.1` हो तो `Host` header की भी जाँच होती है (DNS-rebinding से बचाव) | `0.0.0.0` |
| `PORT` | server का port | `8080` |
| `VIDEOMAKER_ALLOWED_ORIGINS` | कौन सी वेबसाइटें (`Origin`) browser से server को बुला सकती हैं, comma से। खाली = कोई नहीं (CORS बंद) | खाली |
| `VIDEOMAKER_CLOUD_URL` | **चलाते समय**: cloud का पता (dev के लिए, सबसे ऊपर चलता है)। **DMG बनाते समय**: ऐप में बंद हो जाता है, नीचे देखो | — |
| `VIDEOMAKER_API_KEY` | API कुंजी सीधे env से (Keychain से ऊपर) | Keychain |
| `VIDEOMAKER_HOME` | ऐप का private folder (Tools, config, कुंजी) | `~/Library/Application Support/VideoMaker` |
| `VIDEOMAKER_TOOLS` | Tools का folder | `<HOME>/Tools` |
| `VIDEOMAKER_ROOT` (या `VIDEOMAKER_WORKSPACE`) | user का काम का folder (Rew, Output, Export) | `~/Movies/VideoMaker` |
| `VIDEOMAKER_TRUSTED_PUBKEY` | manifest के हस्ताक्षर की जाँच की दूसरी सार्वजनिक कुंजी (base64) | ऐप में बंधी कुंजी |
| `VIDEOMAKER_ALLOW_INSECURE=1` | सिर्फ़ परीक्षण: बिना https के cloud | बंद |
| `VIDEOMAKER_SECRET_STORE=file` | Keychain की जगह `.secrets` फ़ाइल (tests/दूसरे OS) | macOS पर Keychain |
| `VIDEOMAKER_VERSION` | उपयोग की गिनती में भेजा जाने वाला ऐप version | `1.0.0` |

Server पर token ज़रूर तय रखो (वरना restart पर बदलेगा), `VIDEOMAKER_ALLOWED_ORIGINS` में सिर्फ़ अपनी web origin डालो, और HTTPS के पीछे चलाओ।

### API कुंजी: user को कभी नहीं दिखती, हर डिवाइस की अलग
- **खाता** वेबसाइट पर ईमेल+पासवर्ड से बनता है। कुंजी वहाँ न दिखती है, न बनती है।
- **ऐप में सिर्फ़ ईमेल+पासवर्ड से login।** पासवर्ड local server के ज़रिए cloud के `POST /api/app/key` को जाता है (कहीं सहेजा नहीं जाता)। cloud **उस डिवाइस के लिए नई, अलग कुंजी** बनाकर देता है, जो macOS **Keychain** में रहती है और UI को कभी नहीं लौटती। डिवाइस का नाम सिर्फ़ platform होता है (macOS/Android...), Mac का नाम या कोई path नहीं।
- **Logout** पर ऐप cloud से भी उस डिवाइस की कुंजी हटा देता है (`DELETE /api/app/key`)।
- **डिवाइस की सूची:** वेबसाइट के Account पेज पर हर डिवाइस दिखता है और **हटाया** जा सकता है; खोया हुआ फ़ोन हटाते ही बंद हो जाता है, बाकी चलते रहते हैं।
- **एक खाते के ज़्यादा से ज़्यादा 5 चालू डिवाइस** (`CLOUD_MAX_DEVICES`)। छठा जुड़ते ही सबसे पुराना अपने-आप हट जाता है।
- **कुंजी की कोई गुप्त-कुंजी (secret) या backup नहीं चाहिए।** database में सिर्फ़ sha256 रहती है, इसलिए server का data जाने पर भी कुंजियाँ नहीं बनाई जा सकतीं। (पुराना `CLOUD_KEY_SECRET` अब किसी काम का नहीं; `.env` से हटा सकते हो।)
- **पासवर्ड बदलने या रीसेट करने पर** उस खाते की सारी डिवाइस-कुंजियाँ और सारे login हट जाते हैं (चोरी हुई कुंजी भी बेकार), सबको दोबारा login करना पड़ता है।
- **Admin** किसी user को "बंद" करे (`/admin` में) तो उसकी सारी कुंजियाँ रद्द होती हैं और वह ऐप से नया login नहीं कर पाता (403 `keyRevoked`); पासवर्ड बदलने/रीसेट से यह नहीं खुलता।
- ऐप में किसी डिवाइस को हटाने/पासवर्ड बदलने के बाद Tools या notifications माँगने पर साफ़ संदेश आता है: "ये डिवाइस अब login नहीं है… दोबारा login करो" (`loginAgain`)।
- Browser (`Origin` header) से `/api/app/key` बंद है, और login जैसी ही दर-सीमा लगती है।
- **PostgreSQL चलाते समय** `/v1` बिना कुंजी के हमेशा बंद है (कोई कुंजी न हो तब भी)। सिर्फ़ dev (JSON files) में पहली कुंजी बनने तक खुला रहता है।
- **पुराने खाते:** पुरानी एक-कुंजी वाली पंक्ति चालू रहती है; ऐप का अगला login नई डिवाइस-कुंजी बनाता है।

### पासवर्ड भूल गए (Forgot password) और ईमेल सेटअप
वेबसाइट: Login पेज पर "Forgot password?" → ईमेल → लिंक `…/reset?token=…` ईमेल पर → नया पासवर्ड। जब तक ईमेल सेट नहीं है, यह लिंक दिखता ही नहीं।
- **लिंक 1 घंटे चलता है, एक ही बार।** नया लिंक माँगते ही पुराना बेकार। token database में सिर्फ़ sha256 में रहता है।
- **जवाब हमेशा एक जैसा** (ईमेल registered है या नहीं, पता नहीं चलता); दर-सीमा: एक ईमेल को घंटे में 3, एक IP से घंटे में 10।
- **लिंक `CLOUD_PUBLIC_URL` से बनता है** (Host header से नहीं), इसलिए कोई लिंक बदलवा नहीं सकता। `https://` ज़रूरी (apne machine par `http://localhost` चलता है)।
- **Admin को बंद किए गए user को** रीसेट ईमेल नहीं जाता।

**ईमेल सेवा कोई भी चलेगी:** `.env` में `MAIL_PROVIDER` बदलो, कोड वही रहता है।

| `MAIL_PROVIDER` | क्या | और क्या चाहिए |
|---|---|---|
| `gmail` | smtp.gmail.com:587 | `MAIL_FROM`, `MAIL_SMTP_USER`=आपका gmail, `MAIL_SMTP_PASSWORD`=**App password** (सामान्य पासवर्ड नहीं चलता) |
| `outlook` | smtp.office365.com:587 | वही तीन |
| `zoho` | smtp.zoho.com:587 (India खाते के लिए `MAIL_SMTP_HOST=smtp.zoho.in`) | वही तीन |
| `yahoo` | smtp.mail.yahoo.com:587 | वही तीन (App password) |
| `sendgrid` | smtp.sendgrid.net:587 | user=`apikey`, password=API key |
| `mailgun` | smtp.mailgun.org:587 | Mailgun का SMTP user/password |
| `brevo` | smtp-relay.brevo.com:587 | Brevo का SMTP user/key |
| `resend` | smtp.resend.com:465 (ssl) | user=`resend`, password=API key |
| `smtp` | कोई भी (SES, अपना mail server...) | `MAIL_SMTP_HOST`, और ज़रूरत हो तो `MAIL_SMTP_PORT`, `MAIL_SMTP_SECURITY`=`starttls`/`ssl`/`none` |
| `webhook` | कोई भी HTTP API (Postmark, Lambda, n8n...) | `MAIL_WEBHOOK_URL` (https), `MAIL_WEBHOOK_TOKEN`। हम JSON भेजते हैं: `{from, fromName, to, subject, text}` |
| `log` | असली ईमेल नहीं, server के log में छपता है | सिर्फ़ local जाँच के लिए (log में लिंक दिखता है) |

सबके साथ: `MAIL_FROM` (भेजने वाला पता; अपने domain का हो तो spam में कम जाता है), चाहो तो `MAIL_FROM_NAME`, और `CLOUD_PUBLIC_URL`। SMTP बिना encryption (`none`) के पासवर्ड सिर्फ़ अपने ही machine को भेजा जाता है। गलत सेटिंग हो तो server शुरू होते ही साफ़ वजह बताकर रुक जाता है।

**जाँच:** `/admin` पर "Email" वाले हिस्से में "टेस्ट भेजो" से अपने पते पर एक ईमेल भेजकर देखो; fail हुआ तो वजह वहीं दिखती है। *(मैंने SMTP की बातचीत नकली server से और log मोड से पूरी जाँची है; असली Gmail/SendGrid वगैरह से नहीं, क्योंकि उनके खाते मेरे पास नहीं। TLS (starttls/ssl) वाला रास्ता भी नकली server पर नहीं परखा।)*

### Cloud का पता DMG में बँधा हुआ
User को "Server address" भरना न पड़े, इसलिए DMG बनाते समय पता env से ऐप में बाँध दिया जाता है:
```bash
VIDEOMAKER_CLOUD_URL=https://cloud.आपका-डोमेन.com ./gradlew :app:desktopApp:packageDmg
```
या `server/.env` में `VIDEOMAKER_CLOUD_URL=https://…` लिख दो (नमूना `server/.env.example`); तब `./gradlew :app:desktopApp:packageDmg` ही काफ़ी है। असली env इस फ़ाइल से ऊपर चलता है। **DMG बाँटने से पहले `server/.env` में `localhost` नहीं, असली https पता होना चाहिए।**
- बँधा हो तो Setup और Settings में पते का खाना दिखता ही नहीं, और user उसे बदल नहीं सकता (Settings API से भेजा गया दूसरा पता चुपचाप नज़रअंदाज़ होता है)। उसे सिर्फ़ API कुंजी (या login) चाहिए।
- पता `https://` से शुरू होना चाहिए (सिर्फ़ `localhost` पर `http://`), वरना build ही रुक जाता है।
- कोई env न दो तो कुछ नहीं बँधता: dev में पता हाथ से भर सकते हो। चलाते समय `VIDEOMAKER_CLOUD_URL` env बँधे पते से ऊपर चलता है (परीक्षण के लिए)।
- पता बदलना हो तो नया DMG बनाना पड़ेगा, इसलिए डोमेन स्थिर रखो।

### Local और Production के अलग env
दो अलग फ़ाइलें, और एक switch से चुनाव:

| | local (डिफ़ॉल्ट) | production |
|---|---|---|
| **Local server / DMG** | `server/.env.local` | `server/.env.production` |
| **Cloud server** | `cloud/.env.local` (या पुरानी `cloud/.env`) | `cloud/.env.production` (नमूना `cloud/.env.production.example`) |
| **चुनने का switch** | कुछ नहीं (या `VIDEOMAKER_ENV=local`, `CLOUD_ENV=local`) | `VIDEOMAKER_ENV=production`, `CLOUD_ENV=production` |

```bash
# local: सब कुछ अपनी मशीन पर
./gradlew :cloud:run
./gradlew :app:desktopApp:run

# production: असली cloud server
CLOUD_ENV=production ./gradlew :cloud:run

# production DMG (cloud का असली https पता `server/.env.production` से बँध जाता है)
VIDEOMAKER_ENV=production ./gradlew :app:desktopApp:packageDmg
```
- फ़ाइल चुनने का क्रम: `*_ENV_FILE` (सीधा path) → `.env.<mode>` → पुरानी `.env`। असली env variable हर फ़ाइल से ऊपर चलता है।
- **DMG/installer** (`package…` वाले tasks) में cloud का पता खाली या `localhost` हो तो build रुक जाता है, ताकि गलती से localhost वाला DMG न बँटे।
- सब `.env.*` फ़ाइलें git में नहीं जातीं (सिर्फ़ `.example` जाती हैं); `chmod 600` रखो।

## Crash / error log (bug dhundhne ke liye)

Sab kuch sirf is computer par rehta hai, kahin bheja nahi jata. Folder: `~/Library/Application Support/VideoMaker/logs/`

| File | Kya hai |
|---|---|
| `crash-<tareekh-samay>.log` | ऐप ya server ka crash, ya fail hui script (aakhri 40 lines). Stack trace + OS/Java/memory/disk ki jaankari. Sabse naye 20 rakhe jate hain. |
| `app.log`, `app.1.log` … | normal log (INFO se upar), 5 MB x 3 me ghoomta hai |

Token, password, API chaabi aur ghar ka folder-naam in files me chhupa diye jate hain. Bug batate waqt bas `logs/` folder ki naye `crash-*.log` bhej do.

## Tools ko external drive par lagana

Setup screen par "Tools kahan lagen" me **Folder chuno** dabao aur drive ka folder chuno; Tools us folder ke andar `VideoMaker-Tools` me lagenge (ऐप ka private folder, kaam ke folder ke andar/upar nahi ho sakta). Python, models aur cache sab usi drive par jate hain, isliye Mac ki jagah nahi bharti. Download poora hone ke baad folder badla nahi ja sakta; drive juda rehna chahiye.

## Crash रिपोर्ट cloud पर भेजना (admin के लिए)

- ऐप **अपने-आप** रिपोर्ट भेजता है (कोई स्विच नहीं)। जो फ़ाइल `logs/crash-*.log` में बनती है वही (घर के फ़ोल्डर का नाम और token हटाकर) cloud को जाती है। cloud ने ले ली तो वह फ़ाइल device से **हटा दी जाती है**। हर 5 मिनट में अधिकतम 5।
- cloud पर रिपोर्ट **डिफ़ॉल्ट 7 दिन** बाद अपने-आप हटती है; admin की Bug रिपोर्ट स्क्रीन पर "कितने दिन" बदल सकते हो (1–365)।
- cloud पर Postgres टेबल `crash_reports` बनती है (नया migration अपने-आप चलता है, cloud दोबारा चालू करो)। सबसे नई 5000 रखी जाती हैं।
- Admin login के बाद डैशबोर्ड पर **🐞 Bug रिपोर्ट** बटन: एक जैसे bug साथ गिने हुए, और हर रिपोर्ट का पूरा stack देखने/हटाने की सुविधा।
- वेब ऐप नया build हो चुका है; cloud (8090) को दोबारा चालू करना होगा।

## Android (ऐप के अंदर ही सब कुछ, कोई server नहीं)

- cloud का पता `local.properties` में (git में नहीं जाती):
```properties
cloud.url.debug=http://10.0.2.2:8090
cloud.url.release=https://cloud.आपका-डोमेन.com
```
  असली phone पर debug के लिए `adb reverse tcp:8090 tcp:8090` चलाकर `cloud.url.debug=http://localhost:8090` रखो। release में `https://` न हो तो build रुक जाता है। debug build में ही http की छूट है।
- सारा data ऐप के private `filesDir` में (`config/`, `projects/`, `models/`, `work/`)। Gallery (Movies/VideoMaker) में सिर्फ़ final video जाती है (`GalleryExporter`, Android 10+)।
- कम से कम 4 GB RAM (4 GB वाले phone Android को ~3.4–3.9 GB दिखाते हैं, इसलिए सीमा 3.4 GB), 3 GB खाली जगह, arm64।
- Debug चलाना: `./gradlew :app:androidApp:installDebug`

### Android: Whisper (फ़ोन पर ही)

- whisper.cpp v1.9.6 (MIT) `app/androidApp/src/main/cpp/third_party/whisper.cpp` में रखा है (सिर्फ़ CPU वाला हिस्सा); build के लिए SDK में NDK 29.0.14206865 और CMake 3.22.1 चाहिए। सिर्फ़ arm64।
- मॉडल: `ggml-small-q5_1.bin` (190 MB, sha256 कोड में पक्का)। पहले मूल source (Hugging Face), न चले तो हमारे cloud से (`/v1/tools/models/android/...`)। बीच में रुके तो वहीं से आगे बढ़ता है।
- cloud पर `cloud-data/models.json` में यह मॉडल जुड़ा है; cloud (8090) दोबारा चालू करने पर वह इसे अपने backup में उतार लेता है (190 MB)। यह desktop को नहीं जाता (group `android`)।
- मॉडल न हो तो autocut सिर्फ़ आवाज़ से चुप्पी काटता है; मॉडल हो तो "um", दोहराव और चुप्पी सब।
