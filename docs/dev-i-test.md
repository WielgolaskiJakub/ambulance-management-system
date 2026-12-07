# Lokalne środowiska dev i test

| Środowisko | PostgreSQL | Spring API | React |
| --- | --- | --- | --- |
| Dev (bez zmian) | localhost:5433 | localhost:8080 | http://localhost:5173 |
| Test | 127.0.0.1:5434 | 127.0.0.1:8081 | http://localhost:5174 |

Test używa bazy `ambulance_management_test` i osobnego wolumenu Dockera. Nie importuj do niego danych deweloperskich ani danych pacjentów. Flyway tworzy ten sam schemat od zera.

## Start testu (PowerShell)

Z katalogu głównego repozytorium, z włączonym Docker Desktop:

```powershell
.\scripts\Start-TestEnvironment.ps1
```

Skrypt tworzy lokalne hasło bazy i odrębny klucz JWT w `$HOME/.ambulance-management/test-local.properties` (poza repozytorium), uruchamia testowego Postgresa i Springa z profilami `test,test-data`. Profil `test-data` dodaje istniejące fikcyjne konta i dane startowe; m.in. konto `manager` z hasłem używanym przez lokalny seeder. W drugim terminalu:

```powershell
cd frontend_ambulance/frontend-ambulance
npm.cmd run dev:test
```

Otwórz http://localhost:5174. Przeglądarka trzyma sesję testu osobno od deva. Swagger testowy: http://127.0.0.1:8081/swagger-ui/index.html.

## IntelliJ lub testy integracyjne

Jeśli uruchamiasz Springa z IntelliJ, zamiast pełnego skryptu uruchom go z przełącznikiem `-DatabaseOnly`. Utwórz nową konfigurację aplikacji jako **Ambulance – test**, ustaw aktywne profile `test,test-data` i **nie kopiuj zmiennych ani opcji nadpisujących połączenie z devowej konfiguracji**. Połączenie i port pochodzą z `application-test.properties`.

Test Springa uruchamiany przez Gradle korzysta z profilu `test`, bez seedera. Po postawieniu testowej bazy uruchom `gradlew.bat test` w katalogu backendu. Testy integracyjne powinny tworzyć własne dane.

Po zakończeniu zatrzymaj terminale Springa i Vite przez Ctrl+C. Z katalogu głównego repozytorium zatrzymaj sam testowy kontener, zachowując jego dane:

```powershell
docker compose --env-file "$HOME/.ambulance-management/test-local.properties" -f compose.test.yaml stop
```
