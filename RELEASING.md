# Releasing

Android releases run from the **Release** GitHub Actions workflow (`.github/workflows/release.yml`). It runs the unit tests, then builds a signed AAB with fastlane and uploads it to Google Play.

## Release an Android build

1. Bump `androidVersionName` in `gradle.properties` (iOS has its own version) in a normal PR and merge it to `master`. Skip this for a new build of the same version.
2. Open **Actions → Release → Run workflow** on `master`.
3. Approve the `release` environment deployment when GitHub asks.
4. The build lands on the Play **internal** track as a draft. Roll it out to testers in the Play Console.
5. When it's ready, promote that same build to production in the Play Console. The workflow never uploads to production.

The run summary shows the version name and code that were uploaded.

### Version numbers

- `versionName` comes from `androidVersionName` in `gradle.properties`.
- `versionCode` is computed when the lane runs: the highest version code on any Play track (internal, alpha, beta, production) plus one. It is passed to Gradle as `-PversionCode` and never committed. Local builds without it use `1`.
- If a run fails because Play says the version code was already used (this happens after an internal draft is discarded), run the workflow again and enter a higher number in **Version code override**. Locally, set `VERSION_CODE_OVERRIDE`.

### Release from a Mac

The same lane runs locally with `bundle exec fastlane android beta`. It needs `local.properties`, `keystore.properties`, both `google-services.json` files and the Play service account key at `fastlane/fastlane_supply_key.json`. All of these are gitignored.

## Where the secrets live

Release secrets are **environment secrets** on the `release` environment (Settings → Environments → release), not repository secrets. The environment requires a reviewer and only allows the `master` branch.

| Secret | What it is |
| -- | -- |
| `PLAY_SERVICE_ACCOUNT_JSON` | Google Play service account key (raw JSON) with release permission for the app |
| `STORE_FILE` | Upload keystore, base64 |
| `KEY_ALIAS`, `KEY_PASSWORD`, `KEY_STORE_PASSWORD` | Upload key alias and passwords |
| `GOOGLE_SERVICES_JSON` | Release `google-services.json`, base64 |
| `GOOGLE_SERVICES_DEBUG` | Debug `google-services.json`, base64 |
| `BASE_URL`, `BASE_URL_DEV` | API base URLs |
| `MIXPANEL_PROD_TOKEN`, `MIXPANEL_DEV_TOKEN` | Mixpanel project tokens |
| `WEB_CLIENT_ID_PROD`, `WEB_CLIENT_ID_DEV` | Google sign-in web client IDs |
| `BILLING_PRODUCT_ID` | Play subscription product ID |

The workflow fails before building if `BASE_URL`, `MIXPANEL_PROD_TOKEN`, `WEB_CLIENT_ID_PROD` or `BILLING_PRODUCT_ID` is empty.

To base64 a file on macOS: `base64 -i file | pbcopy`.

## Rotate a secret

- **Play service account key:** in Google Cloud Console, create a new JSON key for the service account, update `PLAY_SERVICE_ACCOUNT_JSON`, run a `beta` release to check it, then delete the old key.
- **Upload key:** if the upload key leaks, request an upload key reset in the Play Console (Setup → App signing). After Google confirms, update `STORE_FILE`, `KEY_ALIAS`, `KEY_PASSWORD` and `KEY_STORE_PASSWORD`.
- **Anything else:** update the environment secret. The next run uses the new value.

## Safety rules for the workflow

The repository is public, so workflow logs can be read by anyone.

- Never print generated files (`local.properties`, `keystore.properties`, `google-services.json`, the keystore) or values derived from secrets.
- Never attach the AAB as an artifact.
- Never use `pull_request_target` in a workflow that can read release secrets.
