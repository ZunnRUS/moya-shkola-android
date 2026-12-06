# Privacy

Моя школа — независимый локальный учебный планировщик для Android. Это не официальный клиент ФГИС «Моя школа» или Госуслуг.

- No backend, data API client, analytics SDK, or advertising SDK. The INTERNET permission is used only by the embedded WebView for official government websites.
- Lessons, homework, calendar events, manually entered grades, subjects, notes, and theme preferences are stored locally.
- Backup export/import is user-initiated and uses Android's Storage Access Framework. JSON backups are written to or read from the location the user selects.
- Reminder alarms and notifications are scheduled locally by Android. Notification permission is requested only when the user enables reminders.
- The app does not read, transmit, export, or directly store Gosuslugi passwords, one-time codes, authorization codes, or tokens. The embedded WebView uses Android's normal site-cookie storage to keep the official website session; the app does not inspect those cookies.
- The app does not automatically read or synchronize grades or electronic diary data. Grades entered in the app are manual local records.
- Official-service buttons open the HTTPS government websites inside a restricted WebView. Links to other domains are handed off to the external browser; invalid TLS certificates are rejected.

External services:
- https://www.gosuslugi.ru/school
- https://myschool.edu.ru/
- https://www.gosuslugi.ru/

Any future data exchange with government or regional education systems must use officially documented and approved interfaces, with a clear legal basis and user-facing disclosure. Scraping authenticated pages or collecting government-service credentials is out of scope.