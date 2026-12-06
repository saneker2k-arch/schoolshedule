КАК СОБРАТЬ
1. Установи Android Studio (developer.android.com/studio).
2. File -> Open -> выбери папку SchoolSchedule. Дождись Gradle Sync (первый раз долго).
3. Телефон: включи "Отладку по USB" и подключи кабелем -> кнопка Run (зелёный треугольник).
   Либо Build -> Build APK(s), скинь app-debug.apk на телефон и установи.
4. На рабочем столе: долгое нажатие -> Виджеты -> Расписание. Растяни до 4x4 или больше.

Поменять предметы или звонки: app/src/main/java/com/example/schedule/Schedule.kt
Поменять цвет стекла: app/src/main/res/drawable/glass_bg.xml

СБОРКА ЧЕРЕЗ GITHUB (без Android Studio)
1. Создай репозиторий на github.com (New repository).
2. Add file -> Upload files. Перетащи СОДЕРЖИМОЕ папки (app, gradle, .github, build.gradle.kts и остальные файлы), не саму папку SchoolSchedule. Commit changes.
3. Вкладка Actions -> Build APK -> дождись зелёной галочки (3-5 минут).
4. Открой завершённый запуск -> внизу Artifacts -> SchoolSchedule-apk -> скачай, распакуй, установи app-debug.apk на телефон.
