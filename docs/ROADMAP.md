# Roadmap

## 0.1.0 — local MVP
- [x] Home dashboard
- [x] Week schedule
- [x] Homework checklist
- [x] Notes and themes
- [x] External links to official services
- [x] No backend or INTERNET permission

## 0.2.0 — study planner
- [x] Updated dashboard and visual design
- [x] Create, edit, and delete lessons
- [x] Create, edit, and complete homework
- [x] Monthly calendar for tests and exams
- [x] Local lesson and event reminders
- [x] Subject and teacher directory
- [x] JSON backup export/import
- [x] Restore scheduled reminders after device restart

## 0.3.0 — integrated portal and grade journal
- [x] Open the official Gosuslugi / My School HTTPS pages inside a restricted WebView
- [x] Use the official Gosuslugi My School `/myschool` entry URL
- [x] Keep non-government links outside the embedded view and reject TLS errors
- [x] Add a local grade journal with average score and manual grade notifications
- [x] Extend JSON backups to version 3 and confirm before overwriting local data
- [ ] Add officially approved grades API integration after operator authorization / agreement

## 0.4.0 — quality and release
- [ ] Add automated unit and UI tests
- [ ] Add accessibility checks and larger text support
- [ ] Add Play Store release signing flow without committing signing keys
- [ ] Add release notes and versioned release artifacts
- [ ] Test on physical devices and different Android versions

All future integrations with FGIS «Моя школа», ESIA, or regional diaries must use officially approved access. Do not scrape authenticated pages or ask users to enter government credentials into this app.

## Федеральная интеграция для всех регионов
- [x] Спроектировать общую модель оценок, домашних заданий и расписания с сохранением идентификаторов источника.
- [x] Описать безопасную схему фонового обновления раз в 30 минут и дедупликацию уведомлений.
- [ ] Получить от оператора ФГИС официальное разрешение, актуальную спецификацию, тестовый контур и реквизиты доступа.
- [ ] Реализовать и проверить федеральный / региональный API-коннектор после получения официального доступа.
- [ ] Провести проверку охвата регионов и корректности согласий ЕСИА перед включением функции пользователям.
