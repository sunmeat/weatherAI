# Weather AI — серверна частина

Android-клієнт отримує координати та прогноз Open-Meteo, а потім відправляє прогноз на Vercel. Сервер генерує чотири блоки українською через Deploy.com (deepseek-ai/deepseek-v4.1-flash). Якщо ШІ недоступний, реальний прогноз залишається на екрані.

## Деплой

1. Імпортуйте sunmeat/weatherAI у Vercel.
2. Framework Preset: Other. Root Directory: server. Production Branch: master. Build Command та Output Directory залиште за замовчуванням.
3. У Settings → Environment Variables додайте KILO_API_KEY (Production; Preview за потреби). Ключ отримайте на https://deploy.com/ (Service API Keys). Назву KILO_API_KEY збережено для сумісності з поточними налаштуваннями Vercel; її значення має бути ключем Deploy.com, а не Kilo. Не комітьте ключ.
4. Deploy (або Redeploy після зміни змінних).
5. Поточний production endpoint: https://weatherai-server.vercel.app/api/weather-ai. Він уже прописаний у MainActivity.java. Для іншого деплою змініть SERVER_URL. Синхронізуйте проєкт в Android Studio.

## Перевірка

GET /api/weather-ai — перевірка доступності функції, не перевіряє API-ключ.
POST /api/weather-ai — Content-Type: application/json.

Приклад тіла:
    {"city":"Одеса","weather":"Зараз +3°C, дощ. Завтра +2…+7°C, імовірність опадів 80%."}

Відповідь містить summary, wish, prediction, joke. Усі чотири поля — непорожні рядки.

Локальні тести без ключа: cd server && npm test.

Endpoint публічний: для production додайте авторизацію і rate limiting. Не передавайте персональні дані до ШІ. Deploy.com може списувати кредити за запити; налаштуйте ліміти перед публічним використанням. Моделі можуть бути тимчасово недоступні; відсутність повторів без історії не гарантується.
