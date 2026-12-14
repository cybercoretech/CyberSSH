# ⚡ CyberSSH — Secure Remote Operations

CyberSSH is Cybercore's Android-first SSH workspace: a focused host manager, interactive remote terminal, and optional AI command copilot. The operator stays in control: suggestions are reviewed before use, and the app never runs an AI-generated command automatically.

🌐 **Project site:** [cybercoretech.github.io/CyberSSH](https://cybercoretech.github.io/CyberSSH/) · [Source code](https://github.com/cybercoretech/CyberSSH)

## 🧭 Current build

CyberSSH now connects to SSH servers with Apache MINA SSHD using password authentication, verifies and pins host keys, and opens a remote PTY shell. The current terminal is a line-oriented remote shell view; full-screen terminal applications, resize signaling, key-based authentication, saved connection profiles, SFTP, and AI integration remain planned. The app never starts a local shell and labels only the remote channel as a session.

> [!NOTE]
> **Early access.** Password login only, and the terminal is a line-oriented shell view. Keep another way into your servers. On first contact the app shows the server's host-key fingerprint in OpenSSH format (as `ssh-keygen -lf` prints it).

## 🧰 Stack

- Kotlin + Jetpack Compose for Android UI
- Apache MINA SSHD for SSH transport and SFTP
- A full terminal renderer (Termux's `terminal-view`/`terminal-emulator` or similar), planned; the libraries are left out until the adapter uses them
- Android Keystore-backed encryption for saved secrets (planned)
- Optional AI providers behind an explicit, user-configured interface (planned)

## 🎨 Identity

The selected mark is **06 / Blacksite Console**: a hardened terminal hatch with graphite titanium, signal cyan, and a lime command cursor. The vector master, PNG, multi-size ICO, Android adaptive icon, and ten-option identity board live in [`brand/`](brand/).

## 📲 Install

- **F-Droid:** add the [Cybercore F-Droid repository](https://cybercoretech.github.io/fdroid/) and install CyberSSH; updates arrive automatically.
- **GitHub:** download `cyberssh.apk` from [Releases](https://github.com/cybercoretech/CyberSSH/releases/latest) and check it with its `.sha256`. Add `https://github.com/cybercoretech/CyberSSH` to Obtainium for updates.

Releases are signed on the maintainer's machine with CyberSSH's own key; the signing-certificate SHA-256 is in each release's notes.

## 🏗️ Build

Install JDK 17 or newer and Android SDK platform 36, then run:

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The release variant is built with `./gradlew assembleRelease`. Without a configured release keystore, Android writes an unsigned APK; sign it with a dedicated distribution key before sharing it. To preview the Pages site locally, run `python3 -m http.server 8080 --directory site` from the repository root and open `http://localhost:8080`.

## 🔐 Security principles

- Probe and display a server's SHA-256 host-key fingerprint before sending credentials on first contact.
- Never silently accept a changed host key; explain the mismatch and stop.
- Keep passwords and passphrases in memory only. Encrypt saved keys and secrets with Android Keystore-backed keys.
- Treat AI as an optional advisor. Send only context the user explicitly selects, redact secrets, label destructive commands, and require a deliberate operator action before terminal input.
- Do not log credentials, private key material, or raw terminal contents by default.

## 📚 Project notes

- [Architecture and delivery plan](docs/ARCHITECTURE.md)
- [Security model](docs/SECURITY.md)
- [Termux terminal integration spike](docs/TERMINAL-INTEGRATION.md)
- [CyberSSH landing page](site/index.html)

### 🧰 Install from source

The project site includes a copyable curl command that downloads the installer script. It builds the pinned CyberSSH source locally and installs a debug-signed APK over ADB. It requires JDK 17+, Android SDK platform 36, and exactly one authorized Android device with USB debugging enabled. Review [`scripts/install-android.sh`](scripts/install-android.sh) before running it. This is a developer/test install, not a public release build. See the [Cybercore F-Droid repository](https://cybercoretech.github.io/fdroid/) for its repository access and app availability.

## 🚀 Connect

1. Enter the SSH host, username, and port (normally `22`).
2. Enter the account password. On first contact, CyberSSH displays the server's SHA-256 fingerprint **before sending the password**. Compare it with a trusted source, then choose **Trust Host & Connect**.
3. After the host key is pinned, CyberSSH authenticates and opens a remote shell. Commands are sent only when you submit them.

Known host fingerprints are stored in app-private preferences, keyed by host and port. A changed key is rejected. Password authentication is currently supported; private-key authentication is not yet available in this release.

### 📦 Release build

```sh
./gradlew assembleRelease
```

Without signing settings this writes `app/build/outputs/apk/release/app-release-unsigned.apk`. Maintainers publish with `tools/release.sh X.Y.Z`, which runs the tests and lint, signs with the release key from `CYBERSSH_RELEASE_*` environment variables (never stored in the repo), checks the certificate and version, then tags and creates the GitHub release.

## 📄 Licensing

CyberSSH is licensed under Apache-2.0; see [LICENSE](LICENSE). Apache MINA SSHD is Apache-2.0. See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
