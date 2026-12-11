# Alamin Pro Max — Live Location to Telegram

A transparent location-sharing tool — **not** hidden, no SMS/camera/mic/contacts
access, no accessibility service, no device admin. Two versions are included.

## 1. Set up a Telegram bot (needed for both versions)
1. In Telegram, message **@BotFather** → `/newbot` → follow the prompts → copy
   the **Bot Token** it gives you.
2. Send any message to your new bot, then open in a browser:
   `https://api.telegram.org/bot<YOUR_TOKEN>/getUpdates`
   and find `"chat":{"id": ... }` — that number is your **Chat ID**.

## 2. Web version (`web/location-share.html`)
- Works immediately in any phone/desktop browser — just open the file.
- Enter the Bot Token and Chat ID, tap **Start**.
- Only sends location while the tab stays open and the screen is on;
  it's a quick way to test before building the full app.
- Host it yourself (e.g. GitHub Pages, Netlify, or a simple local server) for
  the easiest access from a phone.

## 3. Android app (`android/` folder)
A real Android Studio project with a foreground service, so it keeps sharing
location in the background and restarts after reboot if it was left on.

**To build it:**
1. Install [Android Studio](https://developer.android.com/studio).
2. Open the `android/` folder as a project.
3. Let Gradle sync (downloads dependencies — needs internet).
4. Connect a device or use an emulator → Run.
5. On first launch, enter the Bot Token, Chat ID and update interval, then
   tap **Start sharing location** and grant the location permission.

**Why there's always a notification:** Android requires any app running a
background location service to show a persistent, visible notification the
whole time it's active. That's intentional here — it means the child's phone
always shows that sharing is on; it can't be made silent.

**Permissions used:** internet, fine/coarse/background location, foreground
service, notifications, boot-restart. Nothing else.

**Not included on purpose:** SMS access, call log, contacts, camera,
microphone, screen recording, accessibility service, device admin/lock — the
uploaded sample app had all of these, which is why it was refused; none of
them are needed for sharing a location.
