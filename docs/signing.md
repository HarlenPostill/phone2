# Release signing

Every phone2 release is signed with one key, the **release keystore**. Android only installs an
update signed with the same key as the installed app, and so does the self-updater (`Updater.kt`).
Lose the key and no installed phone2 can ever be updated again: people have to uninstall and
reinstall a build signed with a new key.

| What | Where |
| --- | --- |
| Keystore file | `~/keys/phone2-release.jks` (outside the repo, never committed) |
| Key alias | `phone2` |
| Password | macOS Keychain, item `phone2-release-keystore` (one password for the store and the key) |
| Backup | Password manager: one item holding the `.jks` as an attachment, the password and the alias |
| Repo config | `keystore.properties` at the repo root (git-ignored), from `keystore.properties.example` |

## Make the key (once)

```sh
mkdir -p ~/keys && chmod 700 ~/keys
keytool -genkeypair -v -keystore ~/keys/phone2-release.jks -alias phone2 \
  -keyalg RSA -keysize 4096 -validity 10000 -storetype PKCS12
chmod 600 ~/keys/phone2-release.jks
```

keytool asks for:

1. **Enter keystore password**: at least 6 characters. Use a long generated one from your password
   manager. Nothing shows as you type. Then it asks you to re-enter it.
2. **First and last name**: your name or a developer name, e.g. `Harlen Postill`. It's written into
   the certificate, which anyone can read from the APK.
3. **Organizational unit**: optional, Enter to skip.
4. **Organization**: optional, e.g. `hrln interactive`.
5. **City or Locality**, **State or Province**: optional.
6. **Two-letter country code**: e.g. `AU`.
7. **Is CN=…, correct? [no]**: type `yes`.

PKCS12 keystores use the store password for the key too, so there's no separate key password.

## Store the password and back it up

```sh
# Keychain, so builds can read it (macOS asks once to let `security` read it: Always Allow)
security add-generic-password -a "$USER" -s phone2-release-keystore -w
# prompts for the password; nothing is echoed or kept in shell history

cp keystore.properties.example keystore.properties   # then set storeFile to ~/keys/phone2-release.jks (full path)
```

Then save a backup in your password manager: a new item "phone2 release keystore" with the
password, the alias `phone2`, and `phone2-release.jks` attached. A second copy on an encrypted
drive is worth having. Don't keep the `.jks` in iCloud Drive, Dropbox, the repo, chat or email.

## Get it back (new Mac, wiped machine, or forgot where things are)

1. Download `phone2-release.jks` from the password manager item into `~/keys/`, then
   `chmod 600 ~/keys/phone2-release.jks`.
2. Put the password back in the Keychain: `security add-generic-password -a "$USER" -s phone2-release-keystore -w`.
3. `cp keystore.properties.example keystore.properties` and set `storeFile`.
4. Check it's the right key: `keytool -list -v -keystore ~/keys/phone2-release.jks -alias phone2`.
   The SHA-256 fingerprint must match the one below.

Read the password back: `security find-generic-password -s phone2-release-keystore -w`.

## Fingerprint

Made 2026-12-10, certificate `CN=Harlen Postill, O=hrln interactive, C=AU`, valid 10,000 days.

```
SHA-256: F4:4F:FC:78:19:84:3F:6B:15:9A:BF:0B:F5:9B:E2:08:9B:69:B5:DB:24:9C:C1:0E:7B:B8:CB:7B:18:6C:BF:17
```

Check a key or an APK against it with
`keytool -list -v -keystore ~/keys/phone2-release.jks -alias phone2` or
`apksigner verify --print-certs phone2-v<version>.apk`.

This is what Google's Android developer verification (Android Developer Console) and Play App
Signing ask for, and what to compare against when restoring a backup.

## CI or another machine without the Keychain

Set `PHONE2_KEYSTORE`, `PHONE2_KEYSTORE_PASSWORD` (and optionally `PHONE2_KEY_ALIAS`) instead of
`keystore.properties`.
