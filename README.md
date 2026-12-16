<!--
     SPDX-FileCopyrightText: 2013 Dominik Schürmann
     SPDX-FileCopyrightText: 2015 Michael Moroni
     SPDX-FileCopyrightText: 2015 Suhail Alkowaileet
     SPDX-FileCopyrightText: 2017 Zach DeCook
     SPDX-FileCopyrightText: 2018-2025 Jochen Sprickerhof
     SPDX-FileCopyrightText: 2018 tomjaguarpaw
     SPDX-FileCopyrightText: 2019-2026 Gitsaibot
     SPDX-FileCopyrightText: 2019 Marcus
     SPDX-FileCopyrightText: 2020 milotype
     SPDX-FileCopyrightText: 2022 Aayush Gupta
     SPDX-FileCopyrightText: 2022 Johannes Wienke
     SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
     SPDX-License-Identifier: GPL-3.0-or-later
-->

# Calendar

A private calendar for Android. It shows the calendars already on your phone: no account, no ads, no
internet permission.

- Home, Day, Week, Month and Year views; drag an event to move it
- Repeating events, reminders, guests and invitations
- Tasks from OpenTasks or Tasks.org, birthdays from your contacts and public holidays
- A second calendar system, such as Hijri or Hebrew dates
- Import and export of `.ics` files, home screen widgets and a quick settings tile

Calendar uses Android's calendar storage. To sync with a CalDAV server, use an app such as
[DAVx⁵](https://www.davx5.com). [PrivacyPolicy.md](PrivacyPolicy.md) lists what the app reads.

## Build

The build needs JDK 21 and the Android SDK. [PvotLib](https://github.com/PVOT-OSS/PvotLib) comes from
its Maven repository; to try changes to it, clone it into `PvotLib/` and it is built from source.

```sh
./gradlew assembleDebug
./gradlew spotlessCheck detekt dependencyGuard :quality:konsist:test lintDebug testDebugUnitTest
```

`./gradlew spotlessApply` fixes formatting. After a wanted dependency change, run
`./gradlew :app:dependencyGuardBaseline`.

## Credits

Forked from [Etar](https://github.com/Etar-Group/Etar-Calendar), an enhanced version of the Android
Open Source Project calendar, with help from the
[Free Software for Android](https://github.com/Free-Software-for-Android/Standalone-Calendar) team.

## License

Copyright (c) 2005-2013, The Android Open Source Project

Copyright (c) 2013, Dominik Schürmann

Copyright (c) 2015-, The Etar Project

GPL-3.0-or-later, except where otherwise noted.
