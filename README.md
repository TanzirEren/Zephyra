# Zephyra – Auto Update System (Firebase RTDB)

Duita app, shob Java diye (UI-o Java code e banano, kono XML layout nei):

| App | Package | Kaj |
|---|---|---|
| **Zephyra Console** (admin) | `com.zephyra.console` | App add, connect key, APK link diye update send, device status dekha |
| **Zephyra Agent** (test app) | `com.zephyra.agent` | Firebase e live shune, APK download + verify + install kore |

Agent app e shudhu 2 ta Java file: `MainActivity.java` ar `Is.java`.

## 1. GitHub e build kora

1. Notun GitHub repo banao, ei folder er shob file upload koro (hidden `.github` folder shoho).
   Phone theke folder upload hoy na, tai: desktop-site mode e upload, othoba Termux:
   ```
   pkg install git
   git init && git add . && git commit -m "zephyra"
   git branch -M main
   git remote add origin https://github.com/USER/REPO.git
   git push -u origin main
   ```
   `.github` upload korte na parle: repo te *Add file > Create new file*, naam e `.github/workflows/build.yml` likho,
   `workflow/build.yml` er content paste koro.
2. **Actions** tab > *Build Zephyra apps* > **Run workflow** (push korleo auto chole).
3. Shesh hole run er niche **Zephyra-APKs** artifact download koro. Tar vitore:
   - `Zephyra-Admin.apk`
   - `Zephyra-Agent-v1.apk`  (eta patch kore install korbe)
   - `Zephyra-Agent-v2-test.apk` (update test er jonno, versionCode 2)

## 2. Firebase setup (ekbar)

1. Firebase console > project > **Realtime Database** > Create. URL ta copy koro.
2. **Authentication** > Email/Password enable.
3. **Project settings** > Web API Key copy koro.
4. Console app e login korar por **Guide > Step 2** theke rules copy kore Realtime Database > Rules e paste + Publish.

## 3. Admin app

Open > Database URL + Web API Key dao > *Create admin account* (prothombar) > login.
Dock er majher orange **+** chaple notun app: connect key ashe. Database URL-o ekhane dekhabe.

## 4. Agent patch (MT Manager)

1. `Zephyra-Agent-v1.apk` MT Manager e tap > **View** > `classes.dex` > open > `com/zephyra/agent/Is.smali`.
2. Search koro ar quote er vitore bodlao:
   - `ZEPHYRA_CONNECT_KEY_HERE` → tomar connect key
   - `ZEPHYRA_DB_URL_HERE` → tomar database URL
3. Save > back > rebuild (Yes) > sign > install.
4. App khulle glass permission box ashbe > **Allow all**.

## 5. Update test

1. `Zephyra-Agent-v2-test.apk` ke MT Manager diye **same signature** e sign koro (v1 jevabe korechile) ar kono direct https link e upload koro
   (GitHub Release asset ba Firebase Storage URL).
2. Admin app > tomar app > link paste > **Send update**.
3. Agent e status dekhbe: Update found > Downloading > Verifying > Installing. Version `v1.0` theke `v2.0` hobe.
   (v2 patch na korleo cholbe: connect key v1 theke mone rakhe.)

## 6. "Direct auto install" niye shotti kotha

- Normal phone e Android **silent install allow kore na**. Prothom update e ek tap lagbe (system "Install" button).
  Agent nijei update install korar por, Android 12+ e porer update gulo onekshomoy tap chhara hoy.
- **Full silent** chaile agent ke *Device Owner* banao (nijer phone e, Google account chhara/factory reset er por):
  ```
  adb shell dpm set-device-owner com.zephyra.agent/.Is\$Adm
  ```
  Tarpor shob install/update ekdom silent.
- Notun APK **same key diye sign** kora hote hobe ar versionCode boro hote hobe.

## 7. Onno app e Is.java bosano

1. `Is.java` copy (package name nijer package e bodlao).
2. `AndroidManifest.xml` theke 4 ta block (`Is$Svc`, `Is$Rcv`, `Is$Boot`, `Is$Adm`) + `res/xml/device_admin.xml` copy.
3. Manifest e permission gulo copy koro.
4. Nijer MainActivity `onResume()` e: `Is.resume(this);`

## Security

- Admin shudhu login kora email e likhte pare (rules).
- Agent shudhu `agents/<connectKey>` porte pare, key chhara keu kichu dekhe na.
- Download kora APK er SHA-256 milano hoy, Android nijei signature check kore.
- `zephyra.jks` ekta **test key**. Nijer production app er jonno nijer keystore banao.
