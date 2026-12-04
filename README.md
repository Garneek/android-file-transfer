## Osmium

Aplikacja służąca do bezprzewodowego transferu plików przez HTTP. Umożliwia ona połączenie w modelu klient-serwer z innym urządzeniem (komputerem stacjonarnym lub innym urządzeniem mobilnym) w sieci lokalnej, gdzie połączenie inicjuje klient. Klient może następnie pushować pliki na serwer, o ile ten na to pozwala.

#### Planowane funkcjonalności:
- Przesył danych pomiędzy telefonem a serwerem
- Przesył zawartości katalogu z telefonu do serwera
- Wybór i pobranie plików z serwera
- Wybór i wgranie plików na serwer
- Opcja usunięcia plików z telefonu po wgraniu ich na serwer
- Wyświetlenie miniaturek obrazów, fragmentów wideo i audio, bez pobrania całego pliku.
- Możliwość zatrzymania i wznowienia przesyłu danych
- Zapis i zmiana ustawień serwera
- Obsługa kilku serwerów
- Możliwość dodania do wgrywanych plików zdjęcia zrobionego w aplikacji 

#### Planowana architektura
- Dane plików i ich fragmentów przechowywane w bazie danych
- Dane katalogów i serwerów przechowywane w bazie danych
- Miniaturki i fragmenty plików przechowywane na dysku w przestrzeni cache aplikacji

[Kod źródłowy](app/src/main/java/com/plat/osmium)  
[Model danych](DATA.md)  
[Viewmodele](VIEWMODELS.md)  
[Projekt w Figmie](https://www.figma.com/design/srLpykh4LJWcoB33OThP62/Osmium-mockup-1)  
[Screenshoty mockupów](resources/mockup)  
