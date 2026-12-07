# Scenariusze w danych demonstracyjnych

## Dane do ręcznego klikania

Seeder działa w devie oraz z profilami `test,test-data`. Dodaje fikcyjne dane także do bazy ze starym seedem, bez usuwania starych rekordów. Zestaw jest dodawany raz na bazę. Daty są liczone względem pierwszego uruchomienia seedera.

- `manager`: kolejka z różnymi priorytetami, wyjazdami bez godziny i zleceniami na kolejne dni. Konsultacja z opisem „DEMO” ma dwie fikcyjne karty pacjentów.
- `demo-driver` (WWL 90101): trasa w trakcie, dwa oczekujące na rozliczenie zlecenia. `demo-return` (WWL 90102): trasa w statusie WAITING. Są widoczne na ekranie rozliczenia po awarii.
- WWL 90104: dwa zamknięte dyżury i trzy zakończone trasy do raportów. Na nocy jedna trasa startuje o 23:30 i kończy o 00:30 (12 km), druga startuje o 00:30 (18 km); trzecią trasę (24 km) wykonano na następnym dyżurze dziennym. Raport liczy trasę na dzień startu.
- Tankowania: do weryfikacji, zweryfikowane i odrzucone. Flota obejmuje też pojazd dostępny z nieznanym stanem paliwa, pojazd poza służbą i pojazd nieaktywny.
