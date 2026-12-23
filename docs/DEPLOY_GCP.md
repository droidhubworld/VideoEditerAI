# JugnuClip Cloud को Google Cloud के Linux server पर चलाना (बिना Docker)

यह guide `:cloud` (Ktor + React वेबऐप + PostgreSQL) को **Google Compute Engine की एक Ubuntu VM** पर चलाने के क़दम देती है।
रास्ता: **Java + PostgreSQL + systemd + Nginx + Let's Encrypt (HTTPS)**। Docker नहीं चाहिए।

> **गुप्त बातें (password, token, DB password, signing key) कभी chat, git या screenshot में न डालो।** वे सिर्फ़ server की `.env` में रहती हैं (`chmod 600`)।

---

## 0. पहले से तय कर लो

| बात | सुझाव |
|---|---|
| Region | `asia-south1` (Mumbai): भारत के users के लिए सबसे तेज़ |
| VM | `e2-medium` (2 vCPU, 4 GB RAM) से शुरू; ज़रूरत पड़े तो बाद में बढ़ाओ |
| OS | Ubuntu 22.04 या 24.04 LTS |
| Disk | 50 GB (SSD)। Models की backup ~2.4 GB, Tools, database, logs |
| Domain | कोई subdomain, जैसे `cloud.आपका-domain.in` (HTTPS के लिए ज़रूरी; ऐप का release build `https://` ही मानता है) |
| बाहर से खुले port | सिर्फ़ **22 (SSH), 80, 443**। 8090 और 5432 बाहर नहीं खुलेंगे |

---

## 1. Google Cloud में VM बनाना

Cloud Console (console.cloud.google.com) में, या अपने Mac पर `gcloud` से।

### 1.1 Project और billing
1. नया project बनाओ (या मौजूदा चुनो) और उसमें **billing** चालू करो।
2. **Compute Engine API** चालू करो (APIs & Services → Library → Compute Engine API)।

### 1.2 Static IP (ताकि IP बदले नहीं)
Console: VPC network → IP addresses → **Reserve external static address** → region `asia-south1`।
या:
```bash
gcloud compute addresses create jugnu-cloud-ip --region=asia-south1
gcloud compute addresses describe jugnu-cloud-ip --region=asia-south1 --format='get(address)'
```
यह IP आगे DNS में लगेगा।

### 1.3 VM बनाओ
```bash
gcloud compute instances create jugnu-cloud \
  --zone=asia-south1-a --machine-type=e2-medium \
  --image-family=ubuntu-2404-lts-amd64 --image-project=ubuntu-os-cloud \
  --boot-disk-size=50GB --boot-disk-type=pd-balanced \
  --address=jugnu-cloud-ip --tags=http-server,https-server
```
### 1.4 Firewall (80 और 443 खोलना)
```bash
gcloud compute firewall-rules create jugnu-allow-web \
  --allow=tcp:80,tcp:443 --target-tags=http-server,https-server
```
(SSH 22 पहले से default में खुला है। 8090 या 5432 के लिए कोई rule **मत** बनाओ।)

### 1.5 DNS
अपने domain के DNS (Hostinger आदि) में एक **A record** बनाओ: `cloud` → वही static IP। फैलने में कुछ मिनट से घंटे लग सकते हैं। जाँच:
```bash
dig +short cloud.आपका-domain.in
```

### 1.6 SSH
```bash
gcloud compute ssh jugnu-cloud --zone=asia-south1-a
```
आगे के सारे commands VM के अंदर चलेंगे (जहाँ "Mac पर" लिखा है, वहाँ अपने Mac पर)।

---

## 2. VM तैयार करना

```bash
sudo apt update && sudo apt -y upgrade
sudo apt -y install openjdk-21-jre-headless postgresql nginx certbot python3-certbot-nginx ufw rsync unzip
java -version          # 21 दिखना चाहिए
```
(Ubuntu 22.04 पर `openjdk-21-jre-headless` न मिले तो `sudo add-apt-repository ppa:openjdk-r/ppa` या Temurin 21 लगाओ।)

एक अलग user जिससे server चलेगा (root से नहीं):
```bash
sudo useradd --system --create-home --home-dir /opt/jugnu --shell /usr/sbin/nologin jugnu
sudo mkdir -p /opt/jugnu/app /opt/jugnu/data
sudo chown -R jugnu:jugnu /opt/jugnu
```

---

## 3. PostgreSQL

```bash
sudo -u postgres psql <<'SQL'
CREATE USER jugnu WITH PASSWORD 'यहाँ-लंबा-गुप्त-password';
CREATE DATABASE videomaker OWNER jugnu ENCODING 'UTF8';
SQL
```
- Postgres default में सिर्फ़ `127.0.0.1` पर सुनता है। वैसा ही रहने दो (बाहर से न खुले)।
- जाँच: `PGPASSWORD=... psql -h 127.0.0.1 -U jugnu videomaker -c '\conninfo'`
- Table पहली बार server चलने पर अपने-आप बन जाती हैं।

---

## 4. अपने Mac पर cloud बनाना और भेजना

### 4.1 वेबऐप (React) बनाओ
```bash
cd /Volumes/MyExternalDrive/projects/VideoMaker/cloud/web-app
npm install
npm run build          # तैयार साइट cloud/src/main/resources/web में जाती है और server के साथ बंध जाती है
```
### 4.2 Server का package बनाओ
```bash
cd /Volumes/MyExternalDrive/projects/VideoMaker
./gradlew :cloud:installDist
ls cloud/build/install/cloud      # bin/ और lib/ दिखने चाहिए
```
### 4.3 VM पर भेजो
```bash
gcloud compute scp --recurse --zone=asia-south1-a cloud/build/install/cloud jugnu-cloud:/tmp/cloud-new
```
VM पर:
```bash
sudo rm -rf /opt/jugnu/app/* && sudo cp -r /tmp/cloud-new/* /opt/jugnu/app/ && sudo chown -R jugnu:jugnu /opt/jugnu/app
```

### 4.4 Tools और models की फ़ाइलें (`cloud-data`)
Cloud यही फ़ोल्डर लोगों को परोसता है (Tools, keywords, models की backup)।

पहली बार, **Mac पर**:
```bash
cd /Volumes/MyExternalDrive/projects/VideoMaker
PUBLISH_MODELS=1 cloud/publish-tools.sh /Volumes/MyExternalDrive/VideoEditor/Tools cloud-data   # अगर नया publish करना हो
```
फिर भेजो (models बड़े हैं, इसलिए `rsync` जो रुककर आगे बढ़ सके):
```bash
# Mac पर: पहले gcloud से SSH config बनवा लो (एक बार)
gcloud compute config-ssh
rsync -avz --progress cloud-data/ jugnu-cloud.asia-south1-a.आपका-project:/tmp/cloud-data/
```
VM पर:
```bash
sudo rsync -a /tmp/cloud-data/ /opt/jugnu/data/ && sudo chown -R jugnu:jugnu /opt/jugnu/data
```
ध्यान:
- **Android के CLIP/Whisper models** (`models/android/...`) फ़ोन को चाहिए: ये फ़ाइलें ज़रूर भेजो (`clip-image.onnx`, `clip-text.onnx`, `clip-tokenizer.model`, Whisper small)।
- `tools-arm64/` Mac की compile की हुई फ़ाइलें हैं; Linux server उन्हें सिर्फ़ परोसता है (user के Mac पर चलती हैं), इसलिए भेजना ठीक है।
- Cloud शुरू होते ही models की backup जाँचता है; कमी हो तो मूल source से भर लेता है (`CLOUD_MIRROR=false` से बंद होता है)।
- **`cloud-data/keys.json`, `users.json` जैसी फ़ाइलें अपने परीक्षण वाली VM पर मत भेजो**: असली server पर users PostgreSQL में रहते हैं। `rsync` में `--exclude keys.json --exclude users.json` लगा दो।

---

## 5. गुप्त मान (`.env`) बनाना

VM पर, गुप्त मान ख़ुद बनाओ (यहाँ से सीधे `.env` में जाएँगे, कहीं दिखाने या चिपकाने की ज़रूरत नहीं):
```bash
openssl rand -hex 32     # CLOUD_ADMIN_TOKEN के लिए
openssl rand -hex 32     # CLOUD_SESSION_SECRET के लिए
```
Signing key (ऐप का manifest हस्ताक्षर): Mac पर `cloud/gen-signing-key.sh` चलाओ, वह निजी कुंजी `CLOUD_SIGNING_KEY` के रूप में देता है और सार्वजनिक कुंजी ऐप में रखता है। **वही निजी कुंजी** server की `.env` में डालो (नई मत बनाओ, वरना पुराने ऐप Tools नहीं मानेंगे)।

फ़ाइल बनाओ:
```bash
sudo -u jugnu nano /opt/jugnu/.env.production
sudo chmod 600 /opt/jugnu/.env.production
```
भीतर (हर `...` आपकी अपनी value):
```ini
PORT=8090
CLOUD_ENV=production
CLOUD_DATA=/opt/jugnu/data

# PostgreSQL
DATABASE_URL=jdbc:postgresql://127.0.0.1:5432/videomaker
DATABASE_USER=jugnu
DATABASE_PASSWORD=...

# Nginx के पीछे + HTTPS
CLOUD_COOKIE_SECURE=true
CLOUD_TRUST_PROXY=true
CLOUD_PUBLIC_URL=https://cloud.आपका-domain.in

# Admin
CLOUD_ADMIN_TOKEN=...
CLOUD_ADMIN_EMAIL=...
CLOUD_ADMIN_PASSWORD=...          # कम से कम 12 अक्षर
CLOUD_SESSION_SECRET=...          # कम से कम 16 अक्षर, कभी बदलना नहीं (बदलने पर सब admin login निकल जाते हैं)
CLOUD_SIGNING_KEY=...

# (वैकल्पिक) "password भूल गए" का email: MAIL_PROVIDER, MAIL_FROM, MAIL_FROM_NAME, MAIL_SMTP_HOST ... (cloud/.env.example देखो)
# CLOUD_MAX_DEVICES, CLOUD_DAILY_DOWNLOAD_BYTES (हर user का रोज़ का download), CLOUD_MIRROR=false
# CLOUD_PROJECT_BYTES=1073741824   # Cloud projects: हर user की जगह (1 GB)। 0 = यह सुविधा बंद
```
`CLOUD_ENV=production` होने पर server `.env.production` को पढ़ता है (काम की निर्देशिका `/opt/jugnu` से)। अगर यह फ़ाइल न मिले तो server चेतावनी देता है।

---

## 6. systemd से अपने-आप चलाना

```bash
sudo nano /etc/systemd/system/jugnu-cloud.service
```
```ini
[Unit]
Description=JugnuClip Cloud
After=network.target postgresql.service
Requires=postgresql.service

[Service]
User=jugnu
Group=jugnu
WorkingDirectory=/opt/jugnu
Environment=CLOUD_ENV=production
Environment=JAVA_OPTS=-Xmx1g
ExecStart=/opt/jugnu/app/bin/cloud
Restart=always
RestartSec=5
NoNewPrivileges=true
ProtectSystem=full
ReadWritePaths=/opt/jugnu

[Install]
WantedBy=multi-user.target
```
```bash
sudo systemctl daemon-reload
sudo systemctl enable --now jugnu-cloud
sudo systemctl status jugnu-cloud --no-pager
journalctl -u jugnu-cloud -f            # log देखना (Ctrl+C से बाहर)
curl -s http://127.0.0.1:8090/v1/health  # {"ok":true} आना चाहिए
```
पहली बार models की backup भरने में समय लग सकता है; log में प्रगति दिखती है।

---

## 7. Nginx और HTTPS

```bash
sudo nano /etc/nginx/sites-available/jugnu-cloud
```
```nginx
server {
    listen 80;
    server_name cloud.आपका-domain.in;

    client_max_body_size 50m;

    location / {
        proxy_pass http://127.0.0.1:8090;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Upgrade $http_upgrade;       # WebSocket
        proxy_set_header Connection "upgrade";
        proxy_buffering off;                          # बड़ी model फ़ाइलें सीधी बहें
        proxy_request_buffering off;
        proxy_read_timeout 3600s;
        proxy_send_timeout 3600s;
    }
}
```
```bash
sudo ln -s /etc/nginx/sites-available/jugnu-cloud /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d cloud.आपका-domain.in      # email दो, शर्तें मानो, "redirect" चुनो
```
Certbot अपने-आप नवीनीकरण (renew) लगा देता है। जाँच: `sudo certbot renew --dry-run`।

Server पर आग़-दीवार (वैकल्पिक, Google के firewall के ऊपर एक और परत):
```bash
sudo ufw allow OpenSSH && sudo ufw allow 'Nginx Full' && sudo ufw enable
```

---

## 8. जाँचना कि सब ठीक है

अपने Mac या फ़ोन से:
```bash
curl -s https://cloud.आपका-domain.in/v1/health      # {"ok":true}
```
1. browser में `https://cloud.आपका-domain.in/` खोलो: वेबऐप दिखे, **Sign up** करके देखो।
2. `/admin` पर admin email + password से login करो।
3. ऐप का release build बनवाओ (अगला हिस्सा), फ़ोन में login करो; Setup में Tools/voice tools उतरें।
4. `https://.../privacy`, `/terms`, `/delete-account` खुलें (Play Store के लिए चाहिए)।

---

## 9. ऐप को नए server की तरफ़ मोड़ना

`local.properties` (प्रोजेक्ट root, git में नहीं जाती):
```properties
cloud.url.release=https://cloud.आपका-domain.in
cloud.url.debug=http://192.168.1.12:8090
```
Release build में `https://` अनिवार्य है (नहीं तो build खुद रुक जाता है)। फिर `./gradlew :app:androidApp:assembleRelease` या DMG बनाओ। Desktop के लिए भी वही पता Setup में चलता है।

---

## 10. बाद का काम

### नया संस्करण चढ़ाना (हर बार)
```bash
# Mac पर
cd /Volumes/MyExternalDrive/projects/VideoMaker/cloud/web-app && npm run build
cd /Volumes/MyExternalDrive/projects/VideoMaker && ./gradlew :cloud:installDist
gcloud compute scp --recurse --zone=asia-south1-a cloud/build/install/cloud jugnu-cloud:/tmp/cloud-new
# VM पर
sudo systemctl stop jugnu-cloud
sudo rm -rf /opt/jugnu/app/* && sudo cp -r /tmp/cloud-new/* /opt/jugnu/app/ && sudo chown -R jugnu:jugnu /opt/jugnu/app
sudo systemctl start jugnu-cloud && journalctl -u jugnu-cloud -n 30 --no-pager
```
नए Tools चढ़ाने हों तो पहले Mac पर `cloud/publish-tools.sh` (और ज़रूरत हो तो `compile-tools.sh`), फिर `cloud-data/tools*` को ऊपर की तरह `rsync` करो (restart ज़रूरी नहीं)।

### Backup (रोज़)
```bash
sudo mkdir -p /opt/jugnu/backup && sudo chown jugnu:jugnu /opt/jugnu/backup
sudo crontab -u postgres -e
# हर रात 2 बजे:
0 2 * * * pg_dump videomaker | gzip > /var/backups/videomaker-$(date +\%F).sql.gz && find /var/backups -name 'videomaker-*.sql.gz' -mtime +14 -delete
```
- Google Cloud में VM disk का **snapshot schedule** भी लगा दो (Compute Engine → Snapshots → Create schedule)। Login और बाक़ी डेटा PostgreSQL में है; Cloud projects की files `/opt/jugnu/data/projects` में हैं। दोनों का backup चाहिए, और files सिर्फ़ snapshot से बचती हैं।
- Disk का अंदाज़ा: users × `CLOUD_PROJECT_BYTES`। 50 GB की disk पर 1 GB हर user = क़रीब 30 भरे हुए खाते। ज़्यादा लोग हों तो disk बढ़ाओ या सीमा घटाओ।
- `.env.production` और signing key की एक कॉपी सुरक्षित जगह (password manager) में रखो।

### सुरक्षा की सूची
- [ ] 8090 और 5432 बाहर से बंद (सिर्फ़ 22/80/443 खुले)
- [ ] `.env.production` की अनुमति `600`, मालिक `jugnu`
- [ ] SSH सिर्फ़ key से (Google का OS Login या key; password login बंद)
- [ ] `sudo apt upgrade` महीने में एक बार; `unattended-upgrades` चालू कर सकते हो
- [ ] admin password लंबा; `CLOUD_ADMIN_TOKEN` किसी को न बताओ
- [ ] HTTPS renew की जाँच (`certbot renew --dry-run`)

### निगरानी
- `journalctl -u jugnu-cloud -f` (cloud का log), `sudo tail -f /var/log/nginx/error.log`
- Admin वेबऐप में Crash रिपोर्ट (retention डिफ़ॉल्ट 7 दिन)
- Google Cloud Monitoring में VM का CPU/disk alert (disk 80% पर चेतावनी)

---

## 11. अटकने पर

| लक्षण | कारण / इलाज |
|---|---|
| `curl .../v1/health` नहीं चलता | `systemctl status jugnu-cloud`, `journalctl -u jugnu-cloud -n 80`: ज़्यादातर `.env.production` या DB password ग़लत |
| `502 Bad Gateway` | cloud चल नहीं रहा (`systemctl start jugnu-cloud`) या पोर्ट अलग |
| Browser में HTTPS नहीं खुलता | DNS का A record/IP ग़लत, या Google firewall में 80/443 नहीं खुले, या certbot नहीं चला |
| Login के बाद फिर निकाल देता है | `CLOUD_COOKIE_SECURE=true` है पर साइट `http` से खोली; या `CLOUD_TRUST_PROXY=true` नहीं |
| Admin login बंद | `CLOUD_ADMIN_PASSWORD` 12 अक्षर से छोटा, या `CLOUD_SESSION_SECRET` 16 से छोटा |
| Models डाउनलोड धीमा/कटता है | Nginx में `proxy_buffering off` और timeouts जाँचो; `CLOUD_DAILY_DOWNLOAD_BYTES` की रोज़ की सीमा देखो |
| "password भूल गए" नहीं भेजता | `MAIL_*` और `CLOUD_PUBLIC_URL` (https) भरे हों |
| Disk भर गया | `du -sh /opt/jugnu/data/*` (`projects` = Cloud projects), `journalctl --vacuum-size=200M`, पुराने backup हटाओ |
| ऐप कहे "cloud तक पहुँच नहीं" | ऐप का `cloud.url.release` वही domain हो; फ़ोन का समय सही हो (HTTPS के लिए) |

---

## सारांश: क्रम से क्या चलाना है
1. GCP project + billing → Static IP → VM → Firewall (80/443) → DNS A record
2. VM पर: `apt` (Java 21, PostgreSQL, Nginx, certbot) → user `jugnu` → DB बनाओ
3. Mac पर: `npm run build` → `./gradlew :cloud:installDist` → `scp`/`rsync` से `app` और `cloud-data` भेजो
4. VM पर: `.env.production` (chmod 600) → `systemd` service → `curl 127.0.0.1:8090/v1/health`
5. Nginx + `certbot` से HTTPS → `curl https://.../v1/health`
6. वेबऐप में Sign up, `/admin` login → `local.properties` में `cloud.url.release` → release build → फ़ोन पर जाँच
7. Backup (pg_dump + snapshot) और security की सूची
