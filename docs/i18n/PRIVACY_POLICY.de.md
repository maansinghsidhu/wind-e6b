# Datenschutzbestimmungen — WindE6B

**Gültig ab:** 28. Dezember 2026  
**Entwickler:** Northfield Software LTD (Maani Singh)  
**Adresse:** 89 Queens Head Road, Birmingham, Großbritannien  
**Kontakt:** maanindersinghsidhu@gmail.com  

## 1. Offline-Betrieb & Lokale Speicherung
WindE6B führt alle E6B-Windreiecksberechnungen, Pisten-Seitenwindzerlegungen, ISA-Druck-/Dichtehöhenberechnungen und ICAO METAR/TAF-Decodierungen zu 100 % lokal auf Ihrem Gerät durch. Flugzeugprofile, Navlog-Etappen und decodierter METAR-Verlauf werden in einer lokalen Room-Datenbank und DataStore-Einstellungen auf Ihrem Gerät gespeichert.

## 2. Optionaler Cloud-Sync & Google-Anmeldung
Die Anmeldung mit Google ist streng optional. Wenn Sie sich für die Anmeldung entscheiden, um Flugzeugprofile und Navlogs geräteübergreifend zu synchronisieren, verwendet WindE6B Google Credential Manager und Firebase Authentication (Identity Platform Mandant `wind-e6b-arzxg`), um nur Ihre synchronisierten Flugplanungsdatensätze in Ihrem privaten Cloud Firestore-Pfad (`/users/{uid}/...`) zu speichern.

## 3. Optionaler KI-Flugwetter-Briefer
Wenn Sie den Pro KI-Flugwetter- & mündlichen Prüfungsbriefer aufrufen, werden Ihr eingefügter METAR/TAF-String und Ihre Routenzusammenfassung an Firebase AI Logic (`gemini-2.5-flash`) gesendet, ausschließlich um Ihre Wetterrisikozusammenfassung und Fragen zur mündlichen Vorbereitung zu generieren. Es werden keine personenbezogenen Daten oder Standorttelemetriedaten übertragen.

## 4. Berechtigungen & Werbung
WindE6B fordert keine sensiblen Laufzeitberechtigungen an (kein Standort-, Kamera-, Mikrofon- oder Kontakte-Zugriff) und zeigt keine Werbung oder Werbe-Tracker von Drittanbietern an.

## 5. Datenlöschung
Sie können lokale Etappen und Profile jederzeit in der App löschen, sich in den Einstellungen abmelden oder die Löschung synchronisierter Cloud-Daten per E-Mail an `maanindersinghsidhu@gmail.com` anfordern.