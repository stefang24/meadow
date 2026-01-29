# 🌿 Meadow - ByStudents4Students

---

## 🔗 Linkovi

- **Figma dizajn:** [Link](https://www.figma.com/design/4CTLnsD2r6y8i1W63zDpOQ/Meadow---Figma?node-id=0-1&t=GZFVk2mQ92xb6td5-1)
- **APK preuzimanje:** [http://softeng.pmf.kg.ac.rs:10036/](http://softeng.pmf.kg.ac.rs:10036/)

---

## 👥 Test Nalozi

| Email                     | Lozinka    | Uloga     |
|---------------------------|------------|-----------|
| `40-2022@pmf.kg.ac.rs`    | `Sifra123` | Admin     |
| `43-2022@pmf.kg.ac.rs`    | `Admin123` | Korisnik  |
| `95-2022@pmf.kg.ac.rs`    | `Lozinka123` | Korisnik |

---

**Mobilna aplikacija za povezivanje studenata radi zajedničkog učenja i druženja**

Meadow je Android aplikacija namenjena isključivo studentima, dizajnirana da omogući jednostavno i bezbedno povezivanje sa kolegama radi zajedničkog učenja, pripreme ispita, rada na projektima ili neformalnih aktivnosti. Registracija je dozvoljena samo putem akademskih mejl adresa, čime se obezbeđuje da su svi korisnici zaista studenti.

---

## 📱 O Projektu

Meadow rešava problem pronalaženja kolega sa kojima studenti mogu da uče iste predmete, dele materijale, rade projekte ili jednostavno izađu na kafu. Za razliku od klasičnih društvenih mreža koje nisu optimizovane za akademsku zajednicu, Meadow pruža potpuno studentski, verifikovan i bezbedan prostor za povezivanje.

### ✨ Ključne Karakteristike

- 🎓 **Verifikovana akademska zajednica** - Pristup samo sa akademskim email-ovima
- 🔒 **Bezbednost na prvom mestu** - Chat tek nakon obostrane saglasnosti
- 🎯 **Personalizovane preporuke** - Algoritam povezuje studente sa sličnim interesovanjima
- 📍 **Zaštita privatnosti** - GPS zona umesto tačne lokacije
- 🤝 **Fleksibilni sastanci** - Organizacija učenja, projekata ili druženja
- 🚫 **Moderacija i zaštita** - Sistem blokiranja i prijavljivanja neprimerenog ponašanja

---

## 🚀 Implementirane Funkcionalnosti

### 1. Registracija i Verifikacija Naloga

- ✅ Registracija isključivo putem akademskog email-a
- ✅ Automatsko slanje verifikacionog mejla sa aktivacionim linkom
- ✅ Obavezno unošenje:
  - Univerzitet (dropdown iz baze)
  - Fakultet (filtriran po univerzitetu)
  - Studijski program (filtriran po fakultetu)
  - Grad studija
  - Nivo i godina studija (OAS1-OAS6, MAS1-MAS2, DAS1-DAS3)
  - Pol (muški, ženski, ne želim da navedem)
- ✅ Obavezna profilna fotografija sa Computer Vision proverom pristojnosti

### 2. Korisnički Profil i Interesovanja

- ✅ Profil sadrži: ime, prezime, fakultet, program, godina studija, grad
- ✅ Izbor interesovanja iz unapred definisanih kategorija:
  - Akademska interesovanja (Matematika, Informatika, Programiranje, itd.)
  - Tipovi aktivnosti (učenje, projekti, kafa, bioskop, sport, itd.)
  - Stil učenja/druženja (mala grupa, veća grupa, online, uživo)
- ✅ Mogućnost izmene interesovanja u bilo kom trenutku

### 3. Preporuke Korisnika

- ✅ Algoritam preporučuje studente na osnovu:
  - Grada
  - Fakulteta/programa
  - Tipova aktivnosti
  - Sličnih akademskih interesovanja
- ✅ Pregled osnovnih podataka i interesovanja preporučenih profila

### 4. Napredna Pretraga sa Filterima

Korisnici mogu pretraživati studente prema:
- ✅ Univerzitet / Fakultet
- ✅ Grad
- ✅ Pol
- ✅ Nivo i godina studija
- ✅ Tip aktivnosti
- ✅ Konkretni predmet
- ✅ Kombinovanje više filtera

### 5. Kreiranje Sastanaka

- ✅ Kreiranje sastanka sa opcijama:
  - Tip aktivnosti (učenje, projekat, kafa, bioskop, događaji)
  - Predmet (za akademske sastanke)
  - Broj učesnika (1-na-1 ili grupa)
  - Preferirani pol (opciono)
  - Vremenski opseg (opciono)
  - Lokacija (čitaonica, biblioteka, kampus, kafić, online)
- ✅ Slanje poziva studentima ili kreiranje otvorenog sastanka
- ✅ Prikaz pridruženih sastanaka i poziva

### 6. Chat Sistem

- ✅ Chat se otvara samo nakon prihvatanja poziva
- ✅ Real-time komunikacija preko SignalR
- ✅ Typing indicators ("piše...")
- ✅ Online/offline status
- ✅ Read receipts (✓✓)
- ✅ Grupni i privatni chat-ovi
- ✅ Lista aktivnih konverzacija

### 7. Bezbednost i Moderacija

- ✅ Blokiranje korisnika
- ✅ Sistem prijavljivanja (report) neprimerenog ponašanja
- ✅ Automatsko banovanje nakon 5 prijava
- ✅ Request za unbanning sa razlogom
- ✅ Admin panel za pregled prijava i banovanih korisnika
- ✅ Blokirani korisnici se ne vide u pretrazi i preporukama

### 8. Mapa i Lokacija

- ✅ Prikaz korisnika na mapi u radijusu (zona umesto tačne GPS lokacije)
- ✅ Filteri na mapi
- ✅ Kliktabilni markeri sa osnovnim podacima
- ✅ Zaštita privatnosti - precizna lokacija se ne prikazuje

### 9. Admin Panel

- ✅ Dashboard sa statistikama
- ✅ Pregled svih prijava korisnika
- ✅ Pregled banovanih korisnika
- ✅ Odobravanje/odbijanje zahteva za unbanning
- ✅ Mogućnost banovanja/odbanovanja korisnika

---

## 🛠️ Tehnologije

### Frontend (Android)
- **Kotlin** - Programski jezik
- **Jetpack Compose** - UI framework
- **Coil** - Učitavanje slika
- **Retrofit** - HTTP klijent
- **SignalR** - Real-time komunikacija
- **OSMDroid** - Prikaz mapa

### Backend
- **ASP.NET Core 8** - Web API framework
- **Entity Framework Core** - ORM
- **PostgreSQL** - Relaciona baza podataka
- **SignalR** - WebSocket komunikacija
- **JWT Authentication** - Autentifikacija

### Dodatne Tehnologije
- **Computer Vision API** - Provera profilnih slika
- **Email Service** - Verifikacioni mejlovi
- **GitLab** - Kontrola verzija i CI/CD

---

## 📊 Baza Podataka

Struktura baze sadrži sledeće tabele:

- **Universities** - Spisak univerziteta
- **Faculties** - Fakulteti povezani sa univerzitetima
- **StudyPrograms** - Studijski programi povezani sa fakultetima
- **Cities** - Gradovi u Srbiji
- **Users** - Korisnički profili
- **Interests** - Definisana interesovanja
- **UserInterests** - Veze korisnika i interesovanja
- **Meetings** - Kreirana događanja/sastanci
- **MeetingParticipants** - Učesnici sastanaka
- **MeetingInvitations** - Pozivi za sastanke
- **Chats** - Chat sobe (privatne i grupne)
- **ChatParticipants** - Učesnici chat-a
- **Messages** - Poruke
- **BlockedUsers** - Blokirani korisnici
- **Reports** - Prijave korisnika
- **BannedUsers** - Banovani korisnici
- **UnbanRequests** - Zahtevi za uklanjanje ban-a
- **Locations** - GPS lokacije korisnika


## 🎯 Implementirane Obavezne Funkcionalnosti

### ✅ Sve obavezne funkcionalnosti iz projektnog zadatka su u potpunosti implementirane:

1. ✅ Registracija i verifikacija naloga sa akademskim email-om
2. ✅ Korisnički profil i sistem interesovanja
3. ✅ Prikaz preporučenih korisnika
4. ✅ Napredna pretraga sa filterima
5. ✅ Kreiranje zahteva za sastanak
6. ✅ Prihvatanje poziva i chat sistem
7. ✅ Bezbednost, prijave i blokiranje
8. ✅ Mapa bez prikaza tačne GPS lokacije

---

## 📱 Instalacija i Pokretanje

### Preduslovi
- Android 8.0 (API 26) ili noviji
- Minimalno 100MB slobodnog prostora

### Korak 1: Preuzmite APK
Preuzmite najnoviju verziju APK fajla sa [http://softeng.pmf.kg.ac.rs:10036/](http://softeng.pmf.kg.ac.rs:10036/)

### Korak 2: Instalirajte
1. Otvorite preuzeti APK fajl
2. Dozvolite instalaciju sa nepoznatih izvora ako je potrebno
3. Pratite uputstva na ekranu

### Korak 3: Registracija
1. Pokrenite aplikaciju
2. Kliknite na "Registruj se"
3. Unesite akademski email (mora biti sa domenom obrazovne institucije)
4. Proverite email i potvrdite nalog
5. Završite registraciju popunjavanjem profila

---

## 🔐 Bezbednosne Mere

- **Email verifikacija** - Obavezna potvrda akademskog email-a
- **Computer Vision** - Automatska provera profilnih fotografija
- **JWT autentifikacija** - Sigurna autentifikacija korisnika
- **Rate limiting** - Zaštita od spam-a i zloupotrebe
- **Middleware provera** - Real-time provera ban statusa
- **Enkripcija** - Sigurna komunikacija preko HTTPS
- **Privacy by design** - GPS zona umesto tačne lokacije

---

## 👨‍💻 Tim

**Projekat razvijen u okviru kursa Programiranje Mobilnih Uređaja**
- Institut za matematiku i informatiku
- PMF Kragujevac
- Akademska godina 2025/2026

---

## 📄 Licenca

Ovaj projekat je razvijen u obrazovne svrhe kao deo kursa PMU na PMF-u u Kragujevcu.

---

## 🐛 Prijava Grešaka

Ukoliko pronađete greške ili imate sugestije, možete:
1. Kreirati issue na GitLab repozitorijumu
2. Kontaktirati razvojni tim preko službenih kanala

---

## 📞 Kontakt

Za dodatna pitanja i informacije, kontaktirajte tim projekta preko:
- GitLab repozitorijuma
- Email: [Vaš email]

---

**🌿 Meadow - Povezujemo studente, gradimo zajednicu! 🎓**