# Calendar

A D-pad-first calendar for the Qin F21 Pro, styled like the Clock app (teal terminal on black). Events are
stored only on the phone.

## Keys
| Where | Keys |
|---|---|
| Month | Arrows: move day - OK: open day - 0: new event - 1/3: previous/next month - 7/9: previous/next year - #: today - *: year view |
| Year | Arrows: move between months - OK: open that month - 7/9: previous/next year - #: today - Back: month |
| Day | OK: edit - 0: new event - Back: month |
| Editor | Date: Left/Right. Time: OK all day on/off, Left/Right 5 min, or type 4 digits (24-hour). Back saves |

## Reminders
A notification at the event's time (09:00 for all-day events). Nothing runs in between. They are
restored after a restart once the phone has been unlocked. A monthly event on the 29th-31st skips
months without that day.

## Releases
Every push to `main` builds a signed APK and publishes it as a release. Add these repository
secrets first (Settings > Secrets and variables > Actions): `KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`. The values used for Clock work here too. Never commit the key.

The font is Cascadia Mono by Microsoft, under the SIL Open Font License (`app/src/main/assets/OFL.txt`).
