# Luna Update

Luna Update is a small app for Android devices, including NVIDIA Shield, other Android TV devices, phones, and tablets. It finds the latest Amazon Luna version, downloads it, and installs it after you confirm.

Amazon Luna is not listed in the Play Store on many of these devices. People usually install Luna by hand from APKMirror, and Luna stops working when Amazon requires a newer version. Luna’s own Update Now button opens the Play Store, which then says the item was not found.

## What it does

- Lets you choose the Fire TV version or the Fire Tablet version.
- Looks up the latest version of that choice on APKMirror.
- Shows the latest version on APKMirror and the release date before downloading.
- Downloads that version and checks that it is Amazon Luna.
- Asks Android to install it, and you confirm the install.
- After a successful install, shows the installed version and the APKMirror release date.
- Then offers **Launch Luna** or **Exit**.
- If Luna’s Update Now opens the Play Store, Luna Update can start instead, so that update path works on devices where Luna is not in the Play Store.
- Deletes its temporary download files after the install finishes, is cancelled, or fails.

## What it is for

It is for people who use Amazon Luna on an Android device and do not want to hunt down and install each new Luna APK by hand. The Fire TV version is the one meant for Shield, Fire Stick, Fire TV, and other TV devices. The Fire Tablet version is the phone and tablet edition. The buttons work with a TV remote and with a touchscreen.

## Install

1. Download `LunaUpdate_1.0.apk` from the [Releases](https://github.com/carrmic/luna-update/releases) page.
2. Install it on the Android device.
3. Allow Luna Update to install apps when Android asks.
4. If you want Luna’s Update Now button to open Luna Update, turn on the Luna Update accessibility service.

## What it does not do

It does not include Amazon Luna itself. It downloads Luna from APKMirror when you ask it to update. It does not install Luna silently. Android still asks you to confirm the install.

Amazon Luna is a product of Amazon. This project is not affiliated with Amazon.
