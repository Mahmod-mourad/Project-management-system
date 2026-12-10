# Releasing Rafqio Projects on Google Play

Run Gradle commands from `android/`, with Java 21 or newer:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## 1. Before the first upload

1. **Deploy the API on HTTPS** (`render.yaml`). Use a paid plan for real users; the free one sleeps
   and the first request after that can time out.
2. **Prepare the hosted database.** Run `scripts/01`, `02`, `03`, `05`, `06` and `07`,
   before the API that needs them is deployed. Never run
   `04-seed-demo-data.sql` there: its password is published in the README. Then create the first
   organisation (below).
3. **Publish the privacy policy.** Fill in every `[...]` in [privacy-policy.md](privacy-policy.md),
   have it checked, and put it on a public `https://` page. The address may hold only letters,
   digits and `. _ ~ / -`.
4. **Check the account rules in Play Console** (see "Closed testing" below). A personal account may
   need two weeks of testing before it can publish.

### Creating an organisation and its first administrator

Without the demo data the database is empty, and no screen creates the first account. In the
Supabase dashboard, add the person under **Authentication → Users** (mark the email confirmed),
then run this in the SQL editor with your own values:

```sql
WITH t AS (
  INSERT INTO tenants (name, domain) VALUES ('Company name', 'company.example') RETURNING id
)
INSERT INTO profiles (id, tenant_id, email, full_name, role)
SELECT u.id, t.id, u.email, 'Full Name', 'admin' FROM auth.users u, t
WHERE u.email = 'admin@company.example';
```

It must report one inserted row. That administrator creates everyone else on the website.

## 2. The upload key (once)

You make it and you keep it. It never goes in the repository.

```bash
keytool -genkeypair -v -keystore ~/rafqio-upload.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Then create `android/keystore.properties` (git already ignores it):

```properties
storeFile=/absolute/path/to/rafqio-upload.jks
storePassword=...
keyAlias=upload
keyPassword=...
```

It holds the password as plain text, so keep it readable by you only
(`chmod 600 keystore.properties`), and keep the key file itself outside the repository.

Back up the `.jks` file and its password (`keytool` uses one for both) somewhere that is not this computer. Turn on
**Play App Signing** when Play Console offers it: Google then holds the app signing key, and a lost
upload key can be reset.

## 3. Build

Raise `versionCode` in `android/app/build.gradle.kts` for every upload (Play refuses a number it
has seen). `versionName` is what people read.

```bash
./gradlew :app:bundleRelease \
  -Pprojects.apiBaseUrl=https://YOUR-API-HOST/api/v1/ \
  -Pprojects.privacyUrl=https://YOUR-SITE/privacy
```

The bundle is `android/app/build/outputs/bundle/release/app-release.aab`. The build stops if either
address is missing. It does **not** stop if `keystore.properties` is missing: the bundle comes out
unsigned and Play rejects it. Check with the command below. The output must say `jar verified.`;
anything else, including `jar is unsigned.`, means do not upload.

```bash
"$JAVA_HOME/bin/jarsigner" -verify app/build/outputs/bundle/release/app-release.aab
```

Keep `app/build/outputs/mapping/release/mapping.txt` for each version. It turns crash traces back
into real names.

## 4. Test the real build on a real phone

Install it from the internal testing track and go through: sign in, each tab, create and edit a
task and a project, open a notification, airplane mode, change password, delete a test account.
Do one pass with TalkBack and large text. None of this has run against an HTTPS server yet.

## 5. Play Console

| Section | What to enter |
| --- | --- |
| Store listing | [listing.md](listing.md) and the images in `graphics/` |
| Privacy policy | The address from step 1 |
| Data safety | [data-safety.md](data-safety.md) |
| App access | A review account (below) |
| Ads | No ads |
| Content rating | Answer the questionnaire: a business productivity tool |
| Target audience | Adults. Not made for children |

**Review account.** Google cannot sign up, so give it a login that works. Create a separate
organisation as in section 1, sign in to the website as its administrator, add a manager account
used only for review (with a password you choose) and some made-up projects and tasks. Give Google
the manager: it shows the most without being the only administrator. If a reviewer deletes it,
make it again before the next submission.

## 6. Closed testing, then production

Internal testing → closed testing → production with a staged rollout (5%, 20%, 50%, 100%).

Personal developer accounts created after 13 November 2023 must run a closed test with at least
12 testers for 14 days in a row before they can apply for production. Organisation accounts are
reported to be exempt. Confirm what your own account shows in Play Console, since these rules
change.

## Forcing an update

If an old version must stop working, set `ANDROID_MIN_VERSION_CODE` on the API host to the lowest
`versionCode` you still accept. Older installs then show only an "update" screen. Do this after the
new version is fully rolled out.

## Not in place yet

- No crash reporting beyond what Play Console collects. Adding one means a new library and a change
  to the privacy policy and Data safety answers.
- The icon is a plain checklist mark. Replace it if the company has a logo.
