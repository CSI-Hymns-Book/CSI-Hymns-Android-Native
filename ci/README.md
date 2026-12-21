# CSI Hymns Android — CI scripts

Helper scripts used by `Jenkinsfile`. Jenkins injects signing credentials and notification tokens at runtime.

## Scripts

| Script | Purpose |
|--------|---------|
| `collect_metadata.sh` | Version via `./gradlew :app:printCiVersion`, git info, tooling → `build_metadata.env` |
| `read_changelog.py` | Latest `changelog.json` entry → `changelog.env` + `changelog_release.txt` |
| `notify_slack.py` | Rich Slack message + APK/AAB uploads |
| `notify_telegram.py` | Compact Telegram message + APK/AAB documents |

## Jenkins credentials (IDs)

| ID | Type |
|----|------|
| `android-keystore` | Secret file (.jks) |
| `android-keystore-password` | Secret text |
| `android-key-alias` | Secret text |
| `android-key-password` | Secret text |
| `google-play-service-account` | Secret file (JSON) |
| `slack-bot-token` | Secret text |
| `slack-build-channel` | Secret text (channel ID) |
| `telegram-bot-token` | Secret text |
| `telegram-chat-id` | Secret text |

## Google Play tracks

| Parameter | Fastlane track |
|-----------|----------------|
| `open` | `beta` (Open Testing, `release_status=completed`) |
| `production` | `production` draft (requires `CONFIRM_PRODUCTION=true`; promote manually in Play Console) |

## Fastlane / Ruby setup

macOS ships Ruby 2.6 at `/usr/bin/bundle`, which breaks native gem builds on modern macOS.
Use **Homebrew Ruby** and its Bundler:

```bash
brew install ruby          # if needed
gem install bundler
bash ci/setup_bundler.sh   # installs gems into vendor/bundle
```

Or manually:

```bash
export PATH="/opt/homebrew/opt/ruby/bin:/opt/homebrew/lib/ruby/gems/4.0.0/bin:$PATH"
bundle config set --local path 'vendor/bundle'
bundle install
```

Verify you're not using system bundler:

```bash
which bundle   # should NOT be /usr/bin/bundle
ruby --version # should be 4.x from Homebrew, not 2.6
```

Add to your shell `~/.zshrc` (optional):

```bash
export PATH="/opt/homebrew/opt/ruby/bin:/opt/homebrew/lib/ruby/gems/4.0.0/bin:$PATH"
```

## Local test

```bash
./gradlew -q :app:printCiVersion
python3 ci/read_changelog.py
BRANCH=main bash ci/collect_metadata.sh ci/build_metadata.env
```

## Store Check, build numbers, release notes and tags

- **Store Check** (runs before any build minute is spent): `ci/store_preflight.sh` runs `ci/store_check.rb`, which
  reads, read-only, every build number Google Play (all uploaded bundles/APKs) and App Store Connect (needs the
  Jenkins file credential `app-store-connect-api-key`) already have. `ci/pick_build_number.py` then picks:
  `BUILD_NUMBER_OVERRIDE` if set; else with `AUTO_BUILD_NUMBER` (default on) the highest of the number in the code
  and each store's highest + 1; else the number in the code. A requested upload that the store would refuse
  (number already used, or an App Store version not above the live one) stops the build here.
  Only the Jenkins workspace uses the picked number; the repo is never edited.
- **Release notes**: `ci/release_notes.py` writes "What's new" (the app's changelog when there is one, else the
  commit subjects since the last release tag, without ci/chore/docs commits) for Google Play and the Telegram report.
- **Tags**: after a store upload `ci/tag_release.sh` tags the commit (`<app>-<android|ios>-v<version>-<build>`) and
  pushes the tag. A failed push is only noted in the report.
- **App Store Connect API key** (`app-store-connect-api-key`, fastlane JSON with `key_id`, `issuer_id`, `key`):
  when present, uploads sign in with it (`ci/asc_key.sh`) instead of the Apple ID in Xcode.
- **Failure reports** include the last console lines once the script approvals for `RunWrapper.getRawBuild` and
  `Run.getLog(int)` are approved in Manage Jenkins > In-process Script Approval.
