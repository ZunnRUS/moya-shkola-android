# Privacy

Моя школа — независимый локальный учебный планировщик для Android. Это не официальное приложение ФГИС «Моя школа» или Госуслуг.

## Data handling in MVP

- The app has no backend, API client, analytics SDK, advertising SDK, or network permission.
- Lessons, homework, notes, and theme preference are stored locally in Android SharedPreferences.
- Android backup is disabled for app data in the manifest.
- Official service buttons open the official website in the user's browser.
- The app does not display a sign-in form and does not request, read, transmit, or store Gosuslugi passwords, one-time codes, authorization codes, or tokens.
- The app does not read school grades or diary data.

## External services

The browser navigates to:
- https://myschool.edu.ru/
- https://www.gosuslugi.ru/

When the user follows an external link, the destination website's own privacy policy and practices apply.

## Future integrations

Any future data exchange with government or regional education systems must use officially documented and approved interfaces, with a clear legal basis and user-facing disclosure. Scraping authenticated pages or collecting Gosuslugi credentials is out of scope.