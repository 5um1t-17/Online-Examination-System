# Online Examination System

A Java 17, Jakarta Servlet/JSP, and JDBC mini project with a choice of MySQL or Supabase PostgreSQL. It includes separate student and administrator login, student registration, MCQ exams, automatic scoring, answer review, question CRUD, and stored exam results.

## Requirements

- JDK 17+
- Maven 3.8+
- MySQL 8+ or a Supabase PostgreSQL project
- Tomcat 10.1 (Jakarta Servlet 6)

## Setup

1. For local MySQL, create and select the database first:
   ```sql
   CREATE DATABASE IF NOT EXISTS online_exam CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   USE online_exam;
   ```
   Then run `sql/schema.sql` in that selected database. The schema file only creates tables, so the same file also works with hosted MySQL databases.
2. Set database environment variables before starting Tomcat, if your local credentials differ from the defaults:
   - `EXAM_DB_URL` (defaults to `jdbc:mysql://localhost:3306/online_exam?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
   - `EXAM_DB_USER` (defaults to `root`)
   - `EXAM_DB_PASSWORD` (defaults to an empty password)
3. Set `EXAM_ADMIN_PASSWORD` to the password you want for the admin account. Optionally set `EXAM_ADMIN_USERNAME` (defaults to `admin`). On every startup, the app creates or updates this account from those environment values. It stores a PBKDF2 password hash, so the configured password is usable after a database reset or password change.
4. Build the WAR from this folder with `mvn clean package` and deploy `target/online-exam-system.war` to Tomcat 10.1.
5. Open `http://localhost:8080/online-exam-system/`. Students can register from the sign-in screen. Use the Admin sign in link for the administrator console.

### Run locally with `.env` on Windows

1. Copy `.env.example` to `.env` and set `TOMCAT_HOME`, `APP_PORT`, `MAVEN_HOME`, `JAVA_HOME`, the local MySQL password, and a strong `EXAM_ADMIN_PASSWORD`.
2. From PowerShell in the project folder, run `.\run-local.ps1`. It loads `.env`, builds the WAR, copies it into Tomcat, and starts Tomcat in the current window.
3. Open `http://localhost:<APP_PORT>/online-exam-system/`. Leave the PowerShell window open while using the app; press `Ctrl+C` there to stop Tomcat.

The real `.env` is ignored by Git. Only `.env.example` is committed; never put real credentials in that example file.

## Optional Supabase PostgreSQL setup

The app chooses the database driver from `EXAM_DB_URL`. Use one set of `EXAM_DB_*` variables at a time. Existing MySQL deployments can keep their current settings.

1. Create a project in the [Supabase Dashboard](https://supabase.com/dashboard). Save its database password privately.
2. Open **Connect** and select **Session pooler**. Copy the host, port, and username from the connection details. The pooler username includes the project reference.
3. In `.env` for local use, or your hosting provider's environment settings, replace the three database variables with values in this format.

   ```text
   EXAM_DB_URL=jdbc:postgresql://<pooler-host>:5432/postgres?sslmode=require&prepareThreshold=0
   EXAM_DB_USER=postgres.<project-ref>
   EXAM_DB_PASSWORD=<your-supabase-database-password>
   ```

4. Set `EXAM_ADMIN_USERNAME` and `EXAM_ADMIN_PASSWORD` as described above, then start or redeploy the app. On startup it creates the PostgreSQL tables from `sql/schema-postgresql.sql` and enables row-level security on them. The database role must own or have the required privileges on these tables.

Use the database password from the project, never a Supabase API key. Keep secrets out of Git. Supabase also offers a transaction pooler on port 6543 for short-lived workloads. If using it, copy its host and username from **Connect** and retain `prepareThreshold=0`. See the [Supabase connection guide](https://supabase.com/docs/guides/database/connecting-to-postgres) for connection modes.

Switching providers starts the app against the selected database. Existing MySQL records are not copied automatically. Back up and migrate them separately if needed.

## How it works

- Students register with a unique email and a password of at least eight characters. Passwords use PBKDF2 with a random salt.
- Admins can write new questions while creating or editing an exam; these questions are added to the reusable question bank. Existing bank questions can also be assigned. Empty exams can be saved as closed drafts, but an exam needs at least one question before it can be opened to students.
- Students can submit unanswered questions; unanswered questions receive zero marks.
- Scoring runs on the server. Each submitted answer is saved with a snapshot of its question and options so past reviews remain readable after question edits or deletion.
- `/admin/questions` provides create, edit, and delete operations. `/admin/results` lists all student attempts.
- Authenticated routes are protected by a servlet filter and role is stored in the HTTP session.

## Public deployment on Railway

The repository includes a `Dockerfile` that builds the WAR and runs it on Tomcat. Railway can build directly from that Dockerfile and provides a public HTTPS domain.

1. Push this project to a GitHub repository, then create a Railway project and deploy the GitHub repository as a service.
2. Add a Railway MySQL database to the same project. Before the web app starts for the first time, import `sql/schema.sql` into the database selected by Railway. You can use the Railway CLI (`railway link`, then `railway connect <MySQL service name>`) and run the schema file with the MySQL client's `source` command, or connect with a SQL client through Railway's TCP proxy.
3. In the web service's Variables tab, add these variables. Replace `MySQL` in the references if your database service has a different name:

   ```text
   EXAM_DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   EXAM_DB_USER=${{MySQL.MYSQLUSER}}
   EXAM_DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}
   EXAM_ADMIN_USERNAME=admin
   EXAM_ADMIN_PASSWORD=<choose-a-strong-password>
   ```

4. Deploy or redeploy the web service after importing the schema and setting the variables. The first successful startup creates the initial admin account.
5. Open the web service's Settings → Networking and generate a public domain. Railway provides HTTPS for the generated domain. To use your own domain, add it in the same Networking section.

Railway's MySQL database is private to the project by default, so the app should use its private MySQL variables. Keep the database password and admin password in Railway Variables; never commit them to GitHub. Check Railway's [current pricing](https://railway.com/pricing) before deploying because resource usage is billed.

## Project structure

```text
src/main/java/com/example/exam/   Servlets, DAO, models, filter, utilities
src/main/webapp/                  JSP views, assets, and Bootstrap styling
sql/schema.sql                    MySQL tables and constraints (local and hosted)
```
