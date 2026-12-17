# Simulare Managerială

Joc managerial pentru seminar: firmele unei grupe concurează pe o piață timp de 12 sau 24 de runde (o lună simulată pe rundă), pe parcursul unui semestru. Profesorul rulează aplicația de Windows; echipele își trimit deciziile de pe telefon, scanând codul QR al firmei lor.

- **Aplicația de Windows (profesor):** [descarcă ultima versiune](https://github.com/GeorgeBogdanDragan/simulare-manageriala/releases/latest/download/Simulare-Manageriala-Setup.exe). Se actualizează singură.
- **Aplicația pentru tabletă (Android):** [descarcă APK-ul](https://github.com/GeorgeBogdanDragan/simulare-manageriala/releases/latest/download/SimulareManageriala.apk). Propune singură versiunile noi.
- **Sincronizare:** laptopul și tableta lucrează pe aceleași date prin cloud (Opțiuni → Sincronizare dispozitive); structura este în `supabase-sync.sql`.
- **Pagina pentru telefoane (echipe):** `s.html`, publicată pe GitHub Pages; se deschide doar din codul QR al firmei.
- **Baza de date:** proiectul Supabase „Simulare Manageriala”; structura este în `supabase.sql`.

Industrii predefinite: bere (piața din aplicația originală), băuturi răcoritoare și apă minerală, înghețată, lactate, ciocolată și dulciuri, cafea, cosmetice și detergenți, ciment și materiale de construcții, anvelope.

## Origine

Reconstruire (2026) a aplicației „Simulare Managerială” realizate în 2004–2005 de Patricia Simion (Informatică Economică), după specificațiile cadrelor didactice de la disciplina „Simularea Proceselor Economice” (conf. dr. ec. Rozalia Nistor, asist. drd. ec. Alexandru Căpățînă), FSEA Galați. Modelul de calcul a fost extras din executabilul original și verificat pe datele rămase în baza originală.

© 2026 George Bogdan Drăgan (reconstruire, extinderi și colectarea pe telefoane).
