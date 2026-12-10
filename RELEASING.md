# Releasing

Android releases run from the **Release** GitHub Actions workflow (`.github/workflows/release.yml`). It runs the unit tests, then builds a signed AAB with fastlane and uploads it to Google Play.

## Release an Android build

1. Open **Actions → Release → Run workflow** on `master`.
2. Pick the **bump**:
   - `patch` (default): 1.2.10 → 1.2.11
   - `minor`: 1.2.10 → 1.3.0
   - `major`: 1.2.10 → 2.0.0
   - `none`: a new build of the current version, with no new tag or GitHub Release
3. Approve the `release` environment deployment when GitHub asks.
4. The build lands on the Play **internal** track as a draft. Roll it out to testers in the Play Console.
5. When it's ready, promote that same build to production in the Play Console. The workflow never uploads to production.

The run summary shows the version name and code that were uploaded. For a new version, the workflow also tags the commit `android-v<version>` and creates a GitHub Release with generated notes.

### Version numbers

- `versionName` comes from git tags. The latest `android-v*` tag is the current version, and the bump picks the next one. The tag and the GitHub Release are created only after Play accepts the upload to the internal track. If you discard that draft in the Play Console, its tag and Release stay, and the next run moves on to the following version. iOS has its own version.
- Local builds use the latest `android-v*` tag in your clone as their version name (`0.0.0` if there is none). Pass `-PandroidVersionName=…` to override it.
- `versionCode` is computed when the lane runs: the highest version code on any Play track (internal, alpha, beta, production) plus one. It is passed to Gradle as `-PversionCode` and never committed. Local builds without it use `1`.
- If a run fails because Play says the version code was already used (this happens after an internal draft is discarded), run the workflow again and enter a higher number in **Version code override**. Locally, set `VERSION_CODE_OVERRIDE`.

### Release from a Mac

The same lane runs locally with `VERSION_BUMP=patch bundle exec fastlane android beta` (the bump defaults to `patch`). It only runs from a commit that is on `origin/master` with no uncommitted changes to tracked files, and it pushes the tag and creates the GitHub Release with your own git and `gh` credentials. If the tag or GitHub Release step fails after the upload, don't re-run: the lane prints the commands to finish by hand. It needs `local.properties`, `keystore.properties`, both `google-services.json` files and the Play service account key at `fastlane/fastlane_supply_key.json`. All of these are gitignored.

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
