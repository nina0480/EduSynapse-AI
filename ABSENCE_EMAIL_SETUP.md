# Automatic absence e-mails to parents: setup

## 1. Copy the files
Extract this zip **on top of** your existing `edusynapse-ai` folder and choose **Replace** when asked.
Only the files listed in the zip are touched (2 are replaced configuration files: `pom.xml` and `application.properties`).

## 2. Update the database (once)
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "source C:/edusynapse-ai/database/absence_email_upgrade.sql"
```
This adds the `guardian_email` column to students and the `absence_notifications` log table. It is safe to run twice.

## 3. Turn e-mail on (Gmail example)
1. Google Account → Security → turn on **2-Step Verification**.
2. Security → **App passwords** → create one → copy the 16-character password (no spaces).
3. In the PowerShell window where you start the backend, add these lines **before** `mvn spring-boot:run`:
```powershell
$env:EDUSYNAPSE_MAIL_ENABLED = "true"
$env:MAIL_USERNAME = "yourname@gmail.com"
$env:MAIL_PASSWORD = "your-16-character-app-password"
```
Without `EDUSYNAPSE_MAIL_ENABLED=true` nothing is sent; absences are logged as **Skipped** so you can still see the feature work.
To test without a real inbox use a free Mailtrap account: `MAIL_HOST=sandbox.smtp.mailtrap.io`, `MAIL_PORT=2525`, and its username/password.

## 4. Try it
1. Restart the backend (and `npm run dev` for the frontend). Sign in as `manager@edusynapse.ai` or the admin (password `demo123`).
2. **Students** → edit a student → fill **Guardian name** and **Guardian email** (use your own address) → Save.
3. **Attendance** → Record → choose that student's branch and today → mark the student **Absent** → **Save attendance**.
4. Open **Notifications**: the row shows Sent (or Skipped/Failed with the reason). Check the inbox.

## Behaviour
* E-mail is sent in the background after attendance is saved, so a slow mail server never delays or breaks saving.
* **One e-mail per student per day.** Saving the same day again does not repeat a sent e-mail; Failed or Skipped ones are retried.
* Not sent when: no guardian email, an invalid address, e-mail disabled, or the absence is older than 3 days (`edusynapse.mail.max-age-days`).
* Excused, Late and Present never trigger an e-mail; only Absent.
* Admin sees all notifications; a branch manager sees their own branch. Faculty cannot open the page.
