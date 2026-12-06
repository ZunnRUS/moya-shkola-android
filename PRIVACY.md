# Privacy

Моя школа — независимый локальный учебный планировщик для Android. Это не официальный клиент ФГИС «Моя школа» или Госуслуг.

- No backend, API client, analytics SDK, advertising SDK, or INTERNET permission.
- Lessons, homework, calendar events, subjects, notes, and theme preferences are stored locally.
- Backup export/import is user-initiated and uses Android's Storage Access Framework. JSON backups are written to or read from the location the user selects.
- Reminder alarms and notifications are scheduled locally by Android. Notification permission is requested only when the user enables reminders.
- The app does not request, read, transmit, or store Gosuslugi passwords, one-time codes, authorization codes, or tokens.
- The app does not read grades or electronic diary data.
- Official-service buttons open external websites in the user's browser.

External services:
- https://myschool.edu.ru/
- https://www.gosuslugi.ru/

Any future data exchange with government or regional education systems must use officially documented and approved interfaces, with a clear legal basis and user-facing disclosure. Scraping authenticated pages or collecting government-service credentials is out of scope.