# Season theme (Lent to Pentecost): parity spec

The Android code in `app/src/main/java/com/reyzie/hymns/ui/season/` is the reference. This document is derived from it and is the parity contract for iOS. Unit tests in `app/src/test/java/com/reyzie/hymns/ui/season/` and `.../data/SeasonAppConfigTest.kt` pin every rule below.

## 1. Calendar

### 1.1 Easter
Western (Gregorian) Easter, using the anonymous Gregorian (Meeus/Jones/Butcher) algorithm in integer arithmetic:

```
a=y%19 b=y/100 c=y%100 d=b/4 e=b%4 f=(b+8)/25 g=(b-f+1)/3
h=(19a+b-d-g+15)%30 i=c/4 k=c%4 l=(32+2e+2i-h-k)%7 m=(a+11h+22l)/451
month=(h+l-7m+114)/31  day=((h+l-7m+114)%31)+1
```

Check values: 2000-04-23, 2008-03-23, 2011-04-24, 2026-04-05, 2027-03-28, 2028-04-16, 2038-04-25, 2285-03-22. For 1583 to 4099 it agrees with Gauss's algorithm, and it always gives a Sunday between 22 March and 25 April.

The year used is always `date.year`. "Today" is the device's local date (`LocalDate.now()`).

### 1.2 Offsets from Easter (E)
| Constant | Days |
|---|---|
| Ash Wednesday | E − 46 |
| Laetare Sunday | E − 21 |
| Palm Sunday | E − 7 |
| Maundy Thursday | E − 3 |
| Ascension Day | E + 39 |
| Pentecost | E + 49 |
| Easter-week last day | E + 7 |

### 1.3 Season for a date (`offset = date − E` in days)
| Offset | Season |
|---|---|
| < −46 | none (null) |
| −46 … −8 | LENT (39 days) |
| −7 … −3 | HOLY_WEEK (5 days: Palm Sunday to Maundy Thursday) |
| −2 | GOOD_FRIDAY |
| −1 | HOLY_SATURDAY |
| 0 … 7 | EASTER_WEEK (8 days) |
| 8 … 38 | EASTERTIDE (31 days) |
| 39 … 48 | ASCENSION (Ascension Day to Pentecost eve, 10 days) |
| ≥ 49 | none (Pentecost and after) |

### 1.4 Counters on a season day
- `lentDay`: before Easter only (otherwise 0). It counts days from Ash Wednesday to the date, inclusive, and leaves out Sundays, so a Sunday repeats Saturday's number. The values are Ash Wednesday 1, Laetare 22, the Saturday before Palm Sunday 34, Palm Sunday 34, Monday of Holy Week 35, Maundy Thursday 38, Good Friday 39 and Holy Saturday 40.
- `eastertideDay`: from Easter on (otherwise 0), `offset + 1`. Easter Day is 1, E+7 is 8, E+8 is 9 and Ascension Day is 40.
- `daysToPalmSunday = (E−7) − date`, `daysToAscension = (E+39) − date`, `daysToPentecost = (E+49) − date`.
- `isLaetare`: date == E−21. `isPalmSunday`: date == E−7. `isEasterDay`: date == E. `isAscensionDay`: date == E+39.

### 1.5 Representative day (admin "force" mode)
If today already falls in the forced season, use today. Otherwise pick an Easter. Use this year's Easter, unless today is after this year's E+49, in which case use next year's. Then the date is:
LENT E−35, HOLY_WEEK E−7, GOOD_FRIDAY E−2, HOLY_SATURDAY E−1, EASTER_WEEK E, EASTERTIDE E+25, ASCENSION E+39.

## 2. Resolution

### 2.1 SeasonMode (remote `season_mode`)
To parse a value, trim it and lowercase it (locale-independent).
- `""` or null → Auto
- `auto` → Auto
- `off` → Off
- an exact season name → Forced(season). The names are `lent`, `holy_week`, `good_friday`, `holy_saturday`, `easter_week`, `eastertide` and `ascension`.
- anything else, such as `good friday`, `holy-week` or `pentecost` → Auto.

The storage values are `auto`, `off` and the lowercase season name.

### 2.2 resolveSeason(today, mode, userEnabled, christmasOn)
The first rule that matches wins:
1. Christmas mode is on → null. Christmas always wins.
2. The user switch is off → null.
3. Auto → the calendar season for today, or null.
4. Off → null.
5. Forced(s) → representative(s, today).

A null result means the normal app, with no season UI anywhere. The theme also provides the season day only when Christmas is off: `LocalSeasonDay = seasonDay if !christmas`.

The result is recomputed whenever the remote config, the user switch, Christmas mode or "today" changes. "Today" is refreshed every time the app resumes. It is not refreshed at midnight while the app stays in the foreground.

### 2.3 Force push (remote `season_force_push_version`)
This runs after every successful config fetch. It does not run on a fetch failure. State: `(userEnabled, appliedVersion?)`.
- The server version is null → no change.
- appliedVersion is null (first run) → adopt it. appliedVersion = server, and the switch is not touched.
- The server version equals appliedVersion → no change.
- Otherwise → userEnabled = true and appliedVersion = server.

Any different number counts as a new push. The admin UI always pushes current + 1. After a push the user may switch the theme off again, and it stays off until the next version.

## 3. Keys

### 3.1 Remote (`app_config` table, jsonb value)
| Key | Type | Parse |
|---|---|---|
| `season_mode` | string | trim, blank → missing |
| `season_force_push_version` | integer | trim, `toLong`; "2.0" or non-numeric → missing |

Both keys are part of the fetched key list. Missing keys never overwrite the cache: the last known value is kept. To return to the calendar, the admin must set `auto`. Deleting the row keeps the last cached value.

### 3.2 Local preferences (Android `settings_prefs`)
| Key | Type | Default | Meaning |
|---|---|---|---|
| `season_theme` | bool | true | User switch ("Season theme: Automatic / Off") |
| `season_intro_seen_<introKey>` | bool | false | One-time intro played |
| `season_force_push_applied` | long | absent | Last applied or adopted push version |
| `season_mode_cached` | string | absent | Cache of `season_mode` |
| `season_force_push_version_cached` | long | absent | Cache of `season_force_push_version` |
| `app_config_override_season_mode` | string | absent | Admin local override. Used only when `app_config_use_local_overrides` is true. |
| `christmas_effects` | enum name | — | Shared with Christmas. `OFF` = still scene. |

Intro keys are `easter_<yyyy-MM-dd of Easter>` and `ascension_<yyyy-MM-dd of Ascension Day>`.

## 4. Texts (SeasonTexts.present)
Each day has these fields:

- `scene`, `emblem` and `chip` (the hero pill)
- `small` (mono caps eyebrow) and `title`
- `sub` (one line, reference first)
- `order` (sub-label of the Order card)
- `panel` (the look of the home panel)
- `badge` (the pill in the inner top bar)
- `bandCenterY` (logical y for the strip crop)
- `introKey`

In the tables below, N is lentDay and D is eastertideDay. `plural(n, "day")` gives "1 day" and "n days" otherwise.

| Day | scene | emblem | chip | small | title | sub | order | panel | badge | bandY |
|---|---|---|---|---|---|---|---|---|---|---|
| Lent (not Laetare) | ROAD | LAMP | `Day N of 40` | `Lent · day N of 40` | The wilderness ¹ | `Forty days and forty nights · Matthew 4:2` ¹ | Lenten service | DUSK | `Day N` | 196 |
| Laetare | ROAD | LAMP | Laetare Sunday | `Lent · Laetare Sunday` | Rejoice | `Rejoice ye with Jerusalem · Isaiah 66:10` | Lenten service | DUSK | `Day N` | 196 |
| Palm Sunday | ROAD | PALM | Palm Sunday | `Holy Week · Palm Sunday` | Hosanna | `Blessed is he that cometh · Matthew 21:9` | Holy Week | DUSK | Palm Sunday | 196 |
| Holy Mon–Wed | ROAD | LAMP | Holy Week | `Holy Week · day N of 40` | Toward Jerusalem | `He stedfastly set his face to go · Luke 9:51` | Holy Week | DUSK | Holy Week | 196 |
| Maundy Thursday | ROAD | LAMP | Maundy Thursday | `Holy Week · Maundy Thursday` | In remembrance | `This do in remembrance of me · Luke 22:19` | Holy Week | DUSK | Maundy Thursday | 196 |
| Good Friday | FRIDAY | CROSS | Good Friday | `Holy Week · Good Friday` | It is finished | `John 19:30 · the sixth to the ninth hour` | Three hours | DARK | Good Friday | 128 |
| Holy Saturday | TOMB | LILY | Holy Saturday | `Holy Week · Holy Saturday` | The stone is sealed | `Matthew 27:66 · Easter dawns tomorrow` | Easter vigil | DARK | Holy Saturday | 200 |
| Easter Day, intro not done | same as Holy Saturday, plus introKey | | | | | | | | | |
| Easter Day, intro done | TOMB | LILY | He is risen | Easter Sunday | He is risen | `Matthew 28:6 · Christ is risen indeed` | Easter service | LIGHT | He is risen | 200 |
| Easter week D 2–8 | GARDEN | LILY | `Day D of 40` | `Easter week · day D of 40` | He is risen | `Matthew 28:6 · Ascension in plural(daysToAscension)` | Easter service | LIGHT | He is risen | 200 |
| Eastertide D 9–21 | EMMAUS | FISH | `Day D of 40` | `Eastertide · day D of 40` | The road to Emmaus | `Luke 24:32 · Ascension in …` | Sunday | DUSK | `Day D` | 236 |
| Eastertide D 22–39 | GALILEE | FISH | `Day D of 40` | `Eastertide · day D of 40` | Breakfast by the sea | `John 21:12 · Ascension in …` | Sunday | SEA | `Day D` | 236 |
| Ascension Day, intro not done | ASCENSION | CLOUD | Ascension | `Ascension Day · the fortieth day` | He was taken up | `Acts 1:9 · Pentecost in plural(daysToPentecost)` | Ascension | SKY | Ascension | 120 |
| Ascension Day, intro done | ASCENSION | CLOUD | Ascension | `Ascension Day · the fortieth day` | He ascended | `Acts 1:11 · Pentecost in …` | Ascension | SKY | Ascension | 120 |
| E+40 … E+48 | ASCENSION | CLOUD | Ascension | Ascensiontide | He ascended | `Acts 1:11 · Pentecost in …` | Ascension | SKY | Ascension | 120 |

¹ The code also has a Lent branch for N ≥ 35, which would show "Toward Jerusalem" with Luke 9:51. It cannot be reached, because Lent ends at N = 34. Days 35 and later are Holy Week, which shows that same text.

Only Easter Day and Ascension Day have an introKey. On those two days the intro "done" state is `introKey seen || intro flipped this session`. On every other day, "done" is true.

The separator is " · " (U+00B7 with spaces). The Keerthane card sub-label is `ಕೀರ್ತನೆಗಳು`.

List titles: LENT "Lenten hymns". HOLY_WEEK and GOOD_FRIDAY "Passion hymns". HOLY_SATURDAY and EASTER_WEEK "Easter hymns". EASTERTIDE "Eastertide hymns". ASCENSION "Ascension hymns".

Drawer season names: Lent, Holy Week, Good Friday, Holy Saturday, Easter, Eastertide, Ascension.

## 5. Colours

### 5.1 Inner-screen palettes (background, surface, ink, muted, accent, line)
| Palette | Used for | Light | Dark |
|---|---|---|---|
| Lent | LENT, HOLY_WEEK, HOLY_SATURDAY | F6F0F4 FFFFFF 2A1F2E 6F5F70 9A5A1E E6DBE3 | 1B1420 261C2C F2E6EE B9A6B8 E8A86E 3A2C40 |
| Friday | GOOD_FRIDAY | F5EFEF FFFFFF 2A1A1E 7A6468 A83A32 E8DCDC | 0F0B0E 1A1317 ECE2E4 A38E94 D0564C 2C2026 |
| Easter | EASTER_WEEK | FBF7EF FFFFFF 2A2230 7B6F80 A87A1C EEE2C8 | 1A1612 241F19 F4ECDC B6AA96 E2B24E 3A3226 |
| Tide | EASTERTIDE | F5F3EE FFFFFF 22262D 6E7480 3B6488 E2DDD0 | 11161C 1A212A E6EBF1 98A4B2 86B2D8 2A3440 |
| Ascension | ASCENSION | F4F8FC FFFFFF 1D2836 66768A 2D6AA6 DCE8F4 | 0F1622 172133 E8EEF6 94A3B8 8CBCEC 26344A |

Light or dark follows the app's theme mode. Priority order: Christmas scheme > season scheme > accent seed > dynamic > default. AMOLED black still overrides the background and surface in dark mode.

### 5.2 Material scheme from the tones
- `container = accent at 18% alpha over surface`
- `variant = accent at 6% over (line at 50% over surface)`
- `onPrimary` (and `onTertiary`) is 15110F when the relative luminance (sRGB) of the accent is greater than 0.45. Otherwise it is white. Dark Lent, Easter and Ascension get the dark ink.

| Role | Value |
|---|---|
| primary, tertiary | accent |
| primaryContainer, tertiaryContainer | container |
| on*Container | ink |
| secondary | muted |
| secondaryContainer, surfaceVariant | variant |
| background | background |
| onBackground, onSurface | ink |
| surface | **dark:** surface. **light:** background |
| onSurfaceVariant, outline | muted |
| outlineVariant | line |
| onSecondary | **dark:** background. **light:** white |

### 5.3 Home panel looks (background, ink, card, cardBorder, iconBg, icon), ARGB
| Look | Background | Ink | Card | Card border | Icon bg | Icon |
|---|---|---|---|---|---|---|
| DARK | FF141017 | FFECE4EF | 09FFFFFF | 12FFFFFF | 2BA07AB5 | FFDCC2E8 |
| LIGHT | FFFBF7EF | FF2A2230 | FFFFFFFF | FFEEE2C8 | FFF6E8C8 | FF946510 |
| DUSK | FF1D1420 | FFF3E6E0 | 0AFFFFFF | 12FFFFFF | 26F0A07A | FFF6C4A2 |
| SKY | FFF4F8FC | FF1D2836 | FFFFFFFF | FFDCE8F4 | FFE1EEFA | FF2D6AA6 |
| SEA | FFF5F3EE | FF22262D | FFFFFFFF | FFE4DFD2 | FFE3EBF2 | FF3B6488 |

The home panel uses these colours in both light and dark app themes. The panel look is fixed by the day, not by the theme.

## 6. Home layout (portrait)
- Full screen with background = panel background. A Column with navigation-bar bottom inset holds the hero and then the panel. There is **no scrolling**, and leftover space stays empty below the panel.
- **Hero:** full width, height `max(0.42 × available height, 220dp)`. The scene sits behind the status bar.
  - The scene is drawn object-fit: cover and anchored bottom-centre in a logical 300 × 360 space.
  - Overlay, inside the status-bar inset:
    - **Menu button:** 40dp circle at start 10dp, top 6dp. Fill #30000000, white 20dp Menu icon. Haptic on tap; opens the drawer.
    - **Chip:** at end 14dp, top 14dp. Background #33000000 (circle shape). White emblem 13dp plus text 11sp SemiBold. Padding 9dp horizontal and 5dp vertical, 5dp gap.
- **Panel:** padding start/end 14, top 14, bottom 16. Vertical gap 10dp.
  - **Title block** (2dp gap):
    - small: uppercase monospace 9sp, letter-spacing 1.4sp, ink 70%
    - title: serif SemiBold 27sp, line height 28sp, 1 line, ellipsis
    - sub: 11sp, ink 75%, 1 line, ellipsis
  - **Exactly 3 cards** in an equal-weight row with 8dp gaps: Hymns ("CSI hymn book"), Keerthane ("ಕೀರ್ತನೆಗಳು"), Order (presentation.order).
    - Card: radius 14, card fill, 1dp border. Padding 6/6/10/9 (start/end/top/bottom). Centred, 4dp gap.
    - Icon tile: 32dp, radius 10, iconBg, icon 19dp.
    - Label 12sp SemiBold. Sub 10sp, ink 75%, 1 line.
  - **M.T. row:** shown only when Mangalore hymns are enabled (`is_mangalore_hymns_enabled`).
    - Full width, same tile style, padding 11 horizontal and 7 vertical, gap 10.
    - Note icon tile, "M.T. Hymns" 13sp SemiBold, "Mangalore tunes" 10sp at 70%, and "›" 18sp at 55%.
  - There is no 4th card and no verse box.
- **Landscape:** a Row with hero weight 1 and panel weight 1.2. The panel gets the status-bar inset.
- **Budget on a 640dp-tall phone:** hero 269, panel about 242, 3-button nav bar about 48, for about 559 in total. It fits without scrolling at font scale 1.0.
- **Actions:**
  - The cards open the CSI section on the Hymns, Keerthane or Order of Service tab.
  - M.T. opens the M.T. section on the Hymns tab.
  - Back from a section returns to the season home.
  - Back on the home leaves the app.
  - The season home replaces the M.T. chooser, which keeps its M.T. row.

### Status bar on home
- Status icons are white while the hero sky is dark. Dark skies: ROAD, FRIDAY, EMMAUS, and TOMB before its intro flips.
- They are normal for GARDEN, GALILEE and ASCENSION, and for TOMB after the flip.
- The override is released when the home leaves the screen.

## 7. Other screens
- **Top bar of every list screen** (`ExpressiveScreenTopBar`):
  - Behind the bar is a still strip of the scene, 64dp plus the status-bar height. It is cropped around `bandCenterY` and fades to the screen background: alpha 0 at 0%, 0.35 at 45%, 0.85 at 80% and 1 at 100%.
  - The `badge` pill (emblem 13dp, 11sp SemiBold, accent tint on accent at 16%) sits before the bar actions, with 6dp end padding.
- **Drawer header:** a 96dp strip with radius 20, inset 16 horizontal and 8 vertical. Below it:
  - emblem 12dp and uppercase `small` (mono 9sp SemiBold, spacing 1.3sp, accent)
  - season name (serif SemiBold 22sp)
  - `sub` (11sp, onSurfaceVariant, 1 line)
- **Hymn reader:** the background colour with an accent wash at 16% alpha that fades to 0 over the top 220dp. It is drawn only, with no bitmaps.
- **Strip frame:** one still frame at t = 8 s. TOMB and GARDEN are in day, ASCENSION is 'after' and TOMB is night on Holy Saturday. It is rendered off the main thread at 0.5× layout resolution, with a single-entry cache. A plain sky gradient shows until it is ready.
- **Settings:** a "Season theme" switch (subtitle "Automatic · Lent to Pentecost" or "Off"). While the switch is on and Christmas is off, a "Scene animation" row opens the shared effects-level dialog.
- **Admin:** a mode picker (Automatic / Off for everyone / Force: <Season>), which writes `season_mode`. A "Force season theme push" button with confirmation writes `season_force_push_version = current + 1`.

## 8. Hero animation and battery
- **Animation is allowed only when all of these hold:** the effects level is not OFF, battery saver is off, and the system animator duration scale is > 0. These are checked when the home is composed. Otherwise a still frame at t = 8 s is shown, and any intro jumps to its end state.
- **Ambient motion:** about 30 fps, with a 28 ms delay after each frame. Any frame gap is clamped to 0.25 s.
- **Idle pause:** 45 s after the last touch, the loop stops unless an intro is running. A touch restarts it.
- **One-time intros**, which play only if the intro key has not been seen:
  - TOMB (Easter Day): full frame rate until 4.2 s, text flips at 2.4 s, settles at 4.2 s.
  - ASCENSION (Ascension Day): full frame rate until 4.6 s, text flips at 3.2 s, settles at 14 s.
  - The intro is marked seen when the text flips. A tap during the intro skips to the end.
  - If animation is off, the intro is marked seen straight away and the after state shows.
- **Start state:** a seen intro starts settled (after). Ascensiontide days after Ascension Day also start settled ('after'). Holy Saturday starts in the before (night) state.
- **Textures:** generated once per scene off the main thread at `clamp(px per logical unit / 2, 1, 2)`. Cloud textures are 1 px per unit. Textures are dropped when the hero leaves composition. If a texture fails to build or the device runs out of memory, the plain sky gradient shows.
