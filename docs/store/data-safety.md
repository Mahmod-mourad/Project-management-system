# Play Console: Data safety answers

Based on the code of version 0.1.0. Revisit when a feature or a library changes.

## Overview questions

| Question | Answer |
| --- | --- |
| Does the app collect or share user data? | Yes, collects |
| Is all collected data encrypted in transit? | Yes (release builds allow HTTPS only) |
| Account creation | The app does not let users create an account. An administrator creates it |
| Can users ask for their data to be deleted? | Yes: in the app, or by writing to the contact in the privacy policy |

## Data types

All are **collected**, **not shared**, and **not processed ephemerally**. Render and Supabase act
as service providers, which Play does not count as sharing.

| Category | Type | Required? | Purpose |
| --- | --- | --- | --- |
| Personal info | Name | Required | App functionality, Account management |
| Personal info | Email address | Required | App functionality, Account management |
| Personal info | User IDs | Required | App functionality, Account management |
| Personal info | Phone number | Optional | App functionality |
| Personal info | Other info: role | Required | App functionality, Account management |
| Personal info | Other info: department | Optional | App functionality |
| App activity | Other user-generated content (projects, tasks) | Optional | App functionality |
| App activity | In-app search history | Optional | App functionality |

Search text goes to the server to find tasks and projects. The app does not save it, but the
host's request logs may, so it is declared as not ephemeral.

Nothing else: no location, contacts, photos, files, financial, health or messaging data, no device
IDs, no analytics, crash or advertising libraries. The only permission is `INTERNET`.
