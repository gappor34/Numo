# Numo: funkcionalna specifikacija

| | |
|---|---|
| **Člani** | Gašper Štuhec Pirnat|
| **Repozitorij** | ‹[https://github.com/…›](https://github.com/gappor34/Numo) |
| **Platforma in orodja** | Android (minSdk ‹vrednost iz `app/build.gradle.kts`›), Kotlin + Jetpack Compose (Material 3), Android Studio |
| **Različica dokumenta** | 0.1, 26. 12. 2026 |

---

## 1. Uvod

### 1.1 Namen

Numo je Android aplikacija za osebne finance. Posamezniku omogoča, da na enem mestu beleži prihodke in odhodke, spremlja ponavljajoče se naročnine in načrtuje mesečno varčevanje. Rešuje problem, da uporabnik po plačilu naročnin in nameravanem varčevanju težko ve, koliko denarja mu je v mesecu še ostalo za porabo. Vsi podatki ostanejo v telefonu uporabnika: aplikacija nima računa, strežnika ali povezave z internetom.

### 1.2 Uporabniki

| Vloga | Opis |
|---|---|
| Uporabnik | Posameznik, ki sam spremlja svoje finance in želi vedeti, koliko denarja mu je v izbranem mesecu še ostalo po odhodkih, naročninah in varčevanju. Druge vloge (npr. skrbnik) ne obstajajo. |

### 1.3 Obseg

**Aplikacija omogoča:**

- vnos profila (ime, spol) ob prvem zagonu in pozdrav, prilagojen spolu,
- beleženje prihodkov in odhodkov s kategorijo, datumom in opombo, vnos zneska po vzoru spletne banke,
- pregled izbranega meseca: stanje, prihodki, odhodki, varčevanje, zadnje transakcije,
- seznam vseh transakcij z filtrom, urejanje (z držanjem) in brisanje (s podrsom),
- upravljanje lastnih kategorij prihodkov in odhodkov,
- naročnine: pregled, naslednja plačila, spremembo cene od izbranega meseca naprej, prekinitev in obnovo,
- mesečno varčevanje po mesecih, trenutne prihranke in pregled prihrankov po mesecih in letih,
- izvoz in uvoz vseh podatkov (datoteka JSON), izbris vseh podatkov, zaslon Zasebnost.

**Izven obsega** (v tej različici aplikacija tega ne dela):

- sinhronizacija med napravami, uporabniški račun, strežnik,
- več valut in več jezikov (aplikacija je samo v evrih in slovenščini),
- obvestila in opomniki zunaj aplikacije,
- grafi in statistika porabe po kategorijah, iskanje po transakcijah,

### 1.4 Slovar pojmov

| Pojem | Pomen v tej aplikaciji |
|---|---|
| Transakcija | Ročno vnesen prihodek ali odhodek z zneskom, kategorijo, datumom in opombo. |
| Kategorija | Ime, s katerim uporabnik razvršča transakcije. Prihodki in odhodki imajo ločena seznama, ki ju uporabnik ureja. |
| Izbrani mesec | Mesec, za katerega aplikacija prikazuje zneske. Enak je na zaslonih Domov, Naročnine in Varčevanje. Privzeto je tekoči mesec. |
| Naročnina | Ponavljajoče se plačilo (mesečno ali letno) z imenom, zneskom in datumom prvega plačila. |
| Plačilo naročnine | Izpeljan odhodek kategorije »Naročnina«, ki se pojavi v mesecu plačila, ko je datum plačila danes ali že mimo. V shrambi ni shranjen, izračuna se iz naročnine. |
| Naslednje plačilo | Prvi datum plačila naročnine po današnjem dnevu. Plačilo na današnji dan velja že za plačano. |
| Sprememba zneska | Zapis, da za plačila naročnine od določenega meseca naprej velja nov znesek. Prejšnja plačila ostanejo po starem. |
| Prekinjena naročnina | Naročnina, za katero se plačila v obdobju prekinitve ne štejejo. Uporabnik jo lahko obnovi. |
| Varčevanje (mesečni cilj) | Znesek, ki ga uporabnik za posamezni mesec nameni za prihranek. Vsak mesec ima lahko svoj znesek. |
| Dejansko privarčevano | Del mesečnega cilja, ki ga je v mesecu res mogoče privarčevati glede na to, koliko je ostalo po odhodkih. |
| Trenutni prihranki | Vsota dejansko privarčevanih zneskov od prvega meseca z ciljem do tekočega meseca. |

---

## 2. Funkcionalne zahteve

**Prioritete (MoSCoW):** **Must**: brez tega aplikacija nima smisla. **Should**: pomembno. **Could**: dobrodošlo. **Won't**: zavestno izpuščeno.

### US-01: Prvi zagon in profil

**Kot** nov uporabnik **želim** ob prvem zagonu vnesti ime in spol, **da** me aplikacija pozdravlja pravilno.

**Prioriteta:** Must

```gherkin
Scenario: Uspešen vnos profila
  Given aplikacija je bila zagnana prvič
  When v polje Ime vpišem »gašper«, izberem Moški in pritisnem Nadaljuj
  Then se odpre zaslon Domov s pozdravom »Pozdravljen, Gašper!«

Scenario: Pozdrav za žensko
  Given zaslon Začnimo s tabo
  When vpišem »Maja« in izberem Ženska
  Then Domov izpiše »Pozdravljena, Maja!«

Scenario: Neveljavno ime
  Given zaslon Začnimo s tabo
  When vpišem »A« ali znake, ki niso črke (npr. »Ana12«)
  Then polje sprejme samo črke, presledek in vezaj (največ 20 znakov), pri enem znaku pa je gumb Nadaljuj onemogočen, dokler ni vsaj 2 znakov in izbranega spola
```

### US-02: Vnos prihodka ali odhodka

**Kot** uporabnik **želim** hitro zabeležiti prihodek ali odhodek, **da** imam pregled nad denarjem.

**Prioriteta:** Must

```gherkin
Scenario: Uspešen vnos odhodka
  Given sem na zaslonu Domov
  When pritisnem Dodaj transakcijo, izberem Odhodek, vpišem števke 4280, izberem kategorijo Hrana, opombo »Mercator« in pritisnem Shrani odhodek
  Then se vrnem na Domov, odhodki meseca so večji za 42,80 € in vnos je najvišji med zadnjimi transakcijami

Scenario: Znesek se vnaša kot v spletni banki
  Given zaslon Dodaj odhodek
  When vpišem števke 0057
  Then polje prikaže 0,57 €, pri števkah 302 pa 3,02 €, negativnih zneskov ni mogoče vnesti

Scenario: Nepopoln vnos
  Given zaslon Dodaj odhodek
  When je znesek 0,00 € ali kategorija ni izbrana
  Then je gumb Shrani onemogočen

Scenario: Lastna kategorija
  Given zaslon Dodaj odhodek
  When pritisnem Nova kategorija in vpišem »Hišni ljubljenčki«
  Then je kategorija izbrana in na voljo pri naslednjih vnosih, pri že obstoječem imenu pa se pokaže »Ta kategorija že obstaja.«
```

### US-03: Pregled meseca

**Kot** uporabnik **želim** na začetnem zaslonu videti, koliko mi je v mesecu še ostalo, **da** vem, koliko lahko še porabim.

**Prioriteta:** Must

```gherkin
Scenario: Izračun stanja
  Given izbrani mesec ima prihodke 2.450,00 €, odhodke 1.327,34 € (z že plačanimi naročninami) in varčevanje 412,66 €, odštevanje varčevanja je vklopljeno
  When odprem Domov
  Then Stanje je 710,00 €

Scenario: Negativno stanje
  Given odhodki in varčevanje presegajo prihodke
  When odprem Domov
  Then je kartica Stanje bordo barve (temnejše od kartice Odhodki) in znesek je negativen

Scenario: Zamenjava meseca
  Given sem na zaslonu Domov
  When odprem izbirnik meseca, z puščicama izberem leto in tapnem mesec
  Then se vsi zneski preračunajo za ta mesec, gumb Tekoči mesec pa me vrne na današnji mesec

Scenario: Prazen mesec
  Given izbrani mesec nima vnosov
  When odprem Domov
  Then seznam izpiše »V tem mesecu še ni vnosov.«
```

### US-04: Seznam in filtriranje transakcij

**Kot** uporabnik **želim** videti vse transakcije meseca in jih filtrirati, **da** najdem določen vnos.

**Prioriteta:** Should

```gherkin
Scenario: Filter prihodkov
  Given zaslon Vse transakcije za izbrani mesec
  When izberem filter Prihodki
  Then se prikažejo samo prihodki, najnovejši je zgoraj

Scenario: Vrstni red pri istem datumu
  Given dva vnosa z istim datumom in plačilo naročnine na isti datum
  When odprem seznam
  Then je višje tisti vnos, ki je bil vnesen kasneje, plačilo naročnine pa je pod ročnimi vnosi

Scenario: Prazen filter
  Given izbrani mesec nima prihodkov
  When izberem filter Prihodki
  Then seznam izpiše »Ni vnosov.«
```

### US-05: Urejanje transakcije

**Kot** uporabnik **želim** popraviti napačno vnesen znesek, kategorijo, datum ali opombo, **da** mi vnosa ni treba brisati in vnašati znova.

**Prioriteta:** Should

```gherkin
Scenario: Urejanje z držanjem
  Given seznam transakcij
  When vnos držim približno 0,8 s
  Then se iz točke dotika razlije barva in odpre se zaslon Uredi prihodek ali Uredi odhodek z izpolnjenimi podatki, po Shrani spremembe pa je vnos posodobljen

Scenario: Navaden tap ne odpre urejanja
  Given seznam transakcij
  When vnos samo tapnem ali prst dvignem prej
  Then se urejanje ne odpre in se nič ne spremeni

Scenario: Držanje plačila naročnine
  Given seznam vsebuje plačilo naročnine
  When ga držim
  Then se odpre urejanje te naročnine
```

### US-06: Brisanje transakcije

**Kot** uporabnik **želim** izbrisati napačen vnos, **da** so podatki pravilni.

**Prioriteta:** Should

```gherkin
Scenario: Izbris s potrditvijo
  Given seznam transakcij
  When vnos podrsam v levo in v oknu Izbrišem? pritisnem Izbriši
  Then je vnos odstranjen in zneski meseca so posodobljeni

Scenario: Preklic izbrisa
  Given sem podrsal vnos v levo
  When v oknu pritisnem Prekliči
  Then vnos ostane in se vrstica vrne na mesto
```

### US-07: Upravljanje kategorij

**Kot** uporabnik **želim** ustvariti in izbrisati svoje kategorije prihodkov in odhodkov, **da** ustrezajo moji porabi.

**Prioriteta:** Should

```gherkin
Scenario: Dodajanje in brisanje kategorije
  Given Nastavitve, Kategorije odhodkov
  When pritisnem Nova kategorija, vpišem »Šport« in jo nato podrsam v levo ter potrdim izbris
  Then je kategorija najprej dodana na seznam, nato izbrisana, obstoječe transakcije s to kategorijo pa se ne spremenijo

Scenario: Zadnja kategorija
  Given seznam ima samo eno kategorijo
  When jo poskusim izbrisati
  Then brisanje ni mogoče in pod seznamom piše »Ostati mora vsaj ena kategorija.«
```

### US-08: Dodajanje naročnine

**Kot** uporabnik **želim** vnesti svojo ponavljajočo se naročnino, **da** se njeni stroški upoštevajo vsak mesec.

**Prioriteta:** Must

```gherkin
Scenario: Uspešen vnos mesečne naročnine
  Given zavihek Naročnine
  When pritisnem Dodaj naročnino, vpišem števke 1549, ime »Netflix«, izberem Mesečna in datum prvega plačila 18. 4. 2026 ter pritisnem Shrani naročnino
  Then se naročnina pojavi med aktivnimi, od aprila 2026 naprej se vsak mesec (do danes) pojavi odhodek »Netflix« 15,49 €, prejšnji meseci pa ostanejo nespremenjeni

Scenario: Nepopolni podatki
  Given zaslon Dodaj naročnino
  When je ime prazno, znesek 0,00 € ali datum ni izbran
  Then je gumb Shrani naročnino onemogočen
```

### US-09: Pregled naročnin in naslednjih plačil

**Kot** uporabnik **želim** videti, koliko naročnin plačujem in kdaj bo naslednje plačilo, **da** me strošek ne preseneti.

**Prioriteta:** Must

```gherkin
Scenario: Skupni strošek meseca
  Given mesečni naročnini 15,49 € in 2,99 € ter letna 131,88 €, ki zapade v juniju
  When v izbirniku izberem december
  Then je skupni mesečni strošek 18,48 €, v juniju pa 150,36 €

Scenario: Zložljiva kartica naslednjih plačil
  Given več naročnin zapade na isti najbližji dan
  When odprem zavihek Naročnine
  Then zaprta kartica Naslednja plačila kaže datum in skupni znesek, po tapu pa še ime in znesek vsake naročnine

Scenario: Plačilo danes
  Given naročnina zapade danes
  When odprem zavihek Naročnine
  Then plačilo velja za plačano (je med transakcijami), kot naslednje plačilo pa se pokaže naslednji datum

Scenario: Opomnik na Domov
  Given naročnina zapade čez 1 do 3 dni
  When odprem Domov
  Then se pod razdelkom Prihajajoče naročnine pokaže z datumom in zneskom, sicer razdelek ni viden
```

### US-10: Urejanje naročnine in sprememba cene

**Kot** uporabnik **želim** popraviti naročnino in zabeležiti podražitev, **da** se pretekli meseci ne spremenijo.

**Prioriteta:** Should

```gherkin
Scenario: Podražitev od izbranega meseca
  Given Netflix s prvim plačilom aprila 2026 po 20,00 €
  When naročnino držim, vpišem 25,00 € in pri Nov znesek velja od izberem avgust 2026
  Then so plačila od aprila do julija 2026 še vedno 20,00 €, od avgusta naprej pa 25,00 €

Scenario: Sprememba za mesec prvega plačila ali prej
  Given naročnina s prvim plačilom v določenem mesecu
  When za nov znesek izberem ta mesec ali prejšnjega
  Then se popravi začetni znesek, kot da bi bil tak že od začetka

Scenario: Navaden tap ne odpre urejanja
  Given seznam naročnin
  When naročnino samo tapnem
  Then se urejanje ne odpre
```

### US-11: Prekinitev in obnova naročnine

**Kot** uporabnik **želim** označiti naročnino kot prekinjeno in jo pozneje obnoviti, **da** se ne zaračunava za mesece, ko je nimam.

**Prioriteta:** Should

```gherkin
Scenario: Prekinitev
  Given aktivna naročnina
  When pri urejanju pritisnem Prekini naročnino in potrdim
  Then se od jutri ne zaračunava več, izgine iz aktivnih naročnin in iz skupnega stroška, v razdelku Prekinjene naročnine pa je vidna z datumom prekinitve, pretekla plačila ostanejo

Scenario: Obnova brez zaračunavanja prekinjenih mesecev
  Given naročnina z mesečnim plačilom 18. dne, prekinjena 5. 3. in obnovljena 10. 6.
  When pregledam plačila
  Then ni plačil 18. 3., 18. 4. in 18. 5., plačilo 18. 6. pa se spet šteje
```

### US-12: Mesečno varčevanje

**Kot** uporabnik **želim** za vsak mesec določiti znesek varčevanja, **da** vidim, koliko mi po varčevanju še ostane.

**Prioriteta:** Must

```gherkin
Scenario: Nastavitev zneska za mesec
  Given zavihek Varčevanje, izbran december 2026
  When vpišem števke 15000 ali pritisnem gumb 150 €
  Then se znesek 150,00 € shrani samo za december, na Domov je varčevanje 150,00 € in stanje je za toliko manjše

Scenario: Izbris in kopiranje
  Given izbrani mesec
  When pritisnem 0 €, ali Kopiraj iz prejšnjega meseca
  Then 0 € odstrani znesek za ta mesec, kopiranje pa vanj prepiše znesek prejšnjega meseca, če prejšnji mesec nima cilja, je gumb siv z besedilom »Prejšnji mesec nima cilja«

Scenario: Varčevanje ni odšteto od stanja
  Given stikalo Odštej varčevanje od stanja je izklopljeno
  When odprem Domov
  Then se stanje ne zmanjša za varčevanje in v povzetku piše »Varčevanje (ni odšteto)«
```

### US-13: Pregled prihrankov

**Kot** uporabnik **želim** videti, koliko sem do zdaj dejansko privarčeval, **da** ocenim, ali dosegam svoje cilje.

**Prioriteta:** Should

```gherkin
Scenario: Dejanski prihranek pod ciljem
  Given cilj 150,00 € in v mesecu prihodki minus odhodki 100,00 €, odštevanje od stanja je vklopljeno
  When odprem Varčevanje
  Then je pri mesecu dejansko privarčeno 100,00 € s pripisom »Načrtovano 150,00 €«, pri minusu −300,00 € pa 0,00 €

Scenario: Prihranki po letih
  Given prihranki v več letih
  When odprem seznam Prihranki po mesecih
  Then spustni meni ponudi leta, seznam kaže mesece izbranega leta, zadnja vrstica pa je Skupaj za to leto

Scenario: Brez nastavljenega cilja
  Given noben mesec nima cilja
  When odprem Varčevanje
  Then je Trenutni prihranki 0,00 € in seznam pojasni, da se bo izpolnil po nastavitvi zneska
```

### US-14: Izvoz in uvoz podatkov

**Kot** uporabnik **želim** izvoziti podatke v datoteko in jih uvoziti nazaj, **da** imam varnostno kopijo.

**Prioriteta:** Should

```gherkin
Scenario: Izvoz
  Given v aplikaciji so podatki
  When v Nastavitvah pritisnem Izvozi podatke in izberem mesto
  Then nastane datoteka numo-podatki-DATUM.json in prikaže se »Podatki so izvoženi.«

Scenario: Uvoz veljavne datoteke
  Given izvožena datoteka
  When pritisnem Uvozi podatke, izberem datoteko in potrdim zamenjavo
  Then se vsi obstoječi podatki zamenjajo s podatki iz datoteke in prikaz se osveži

Scenario: Neveljavna datoteka ali preklic
  Given poljubna datoteka, ki ni kopija Numo
  When jo izberem pri uvozu ali v izbirniku pritisnem preklic
  Then se pokaže »Datoteka ni veljavna kopija aplikacije Numo.« oziroma se nič ne zgodi, obstoječi podatki so nespremenjeni
```

### US-15: Izbris vseh podatkov

**Kot** uporabnik **želim** izbrisati vse svoje podatke iz telefona, **da** aplikacijo vrnem v začetno stanje.

**Prioriteta:** Should

```gherkin
Scenario: Potrjen izbris
  Given v aplikaciji so podatki
  When v Nastavitvah pritisnem Izbriši vse podatke in potrdim z Izbriši vse
  Then so izbrisani vsi podatki in predpomnilnik, aplikacija pa se vrne na zaslon dobrodošlice

Scenario: Preklic izbrisa
  Given odprto okno Izbrišem vse podatke?
  When pritisnem Prekliči
  Then podatki ostanejo nespremenjeni
```

### US-16: Zasebnost

**Kot** uporabnik **želim** vedeti, kaj aplikacija shranjuje in kam gredo moji podatki, **da** ji lahko zaupam.

**Prioriteta:** Could

```gherkin
Scenario: Ogled zaslona Zasebnost
  Given Nastavitve
  When pritisnem Zasebnost
  Then se prikažejo kartice: podatki ostanejo v telefonu, kaj shranjujemo, česa ne zbiramo, tvoje pravice in varnost

Scenario: Brez povezave
  Given naprava je brez interneta
  When odprem Zasebnost
  Then je vsebina enaka, ker je zaslon statičen
```

### Won't (zavestno izpuščeno)

- Obvestila in opomniki zunaj aplikacije: sprva načrtovani, odstranjeni, ker jih ni bilo mogoče zanesljivo preizkusiti. Opomnik ostaja v aplikaciji (Prihajajoče naročnine na Domov).
- Več valut in več jezikov: aplikacija je samo v evrih in slovenščini.
- Sinhronizacija v oblak in uporabniški računi: aplikacija je namenoma brez strežnika.
- Grafi, statistika po kategorijah in iskanje: za to različico ni časa.
- Skeniranje položnic (UPN QR), povezava z banko.
- Zaklep aplikacije, šifriranje izvožene datoteke, temni način.
- Ponavljajoči se prihodki, mesečni limiti po kategorijah.
- Popravek zneska v že plačanih mesecih naročnine (samo sprememba od izbranega meseca naprej).

---

## 3. Nefunkcionalne zahteve

| Oznaka | Kategorija | Zahteva | Kako preverimo |
|---|---|---|---|
| NFR-01 | Zmogljivost | Zaslon Domov je viden najkasneje 3 s po zagonu aplikacije (vključno z začetnim zaslonom) pri 1000 transakcijah in 50 naročninah na emulatorju Pixel 8. | Uvoz testne datoteke JSON, štoparica od tapa na ikono do prikaza Domov. |
| NFR-02 | Zmogljivost | Od pritiska na Shrani do posodobljenega seznama mine manj kot 1 s pri 1000 transakcijah (emulator Pixel 8). | Ročna meritev z isto testno datoteko. |
| NFR-03 | Zasebnost (MASVS-PRIVACY, MASVS-NETWORK) | Aplikacija ne pošilja podatkov iz naprave. V `AndroidManifest.xml` ni dovoljenja INTERNET ali drugih dovoljenj. | Pregled manifesta in Network Inspector v Android Studiu (brez zahtev). |
| NFR-04 | Varnost (MASVS-STORAGE) | Podatki so v zasebni shrambi aplikacije (`SharedPreferences`, `MODE_PRIVATE`), drugim aplikacijam niso dostopni. Izvožena datoteka je nešifrirana in zaslon Zasebnost uporabnika na to opozori. | Pregled kode in zaslona Zasebnost. |
| NFR-05 | Dostopnost | Glavni gumbi (Shrani, Nadaljuj, Dodaj transakcijo) so visoki vsaj 48 dp, spodnji zavihki 48 dp. Besedilo je veliko vsaj 12 sp. | Layout Inspector. |
| NFR-06 | Združljivost | Aplikacija deluje na Androidu ‹minSdk iz `build.gradle.kts`› in novejših. Koda uporablja `java.time`. | Zagon na emulatorju z najnižjo in najvišjo podprto različico. |
| NFR-07 | Zanesljivost | Aplikacija v celoti deluje brez povezave. Po zaprtju in ponovnem zagonu so vsi vneseni podatki ohranjeni. | Način letalo, vnos, ročno zaprtje aplikacije, ponoven zagon. |
| NFR-08 | Zanesljivost (celovitost) | Uvoz neveljavne datoteke ne spremeni obstoječih podatkov: datoteka se preveri pred zapisom. | Uvoz pokvarjene datoteke JSON in datoteke druge aplikacije. |
| NFR-09 | Uporabnost | Dodajanje odhodka z zaslona Domov zahteva največ 7 dotikov (brez tipkanja zneska in opombe). | Štetje dotikov pri ročnem testu. |
| NFR-10 | Natančnost prikaza | Zneski se prikazujejo v evrih na dve decimalki v slovenskem zapisu (npr. 1.234,56 €). Pri vnosu zneska je dovoljenih največ 9 števk. | Ročni test z robnimi vrednostmi (0,01, 9.999.999,99). |
| NFR-11 | Jezik | Vsi napisi so v slovenščini, črke č, š in ž so pravilno prikazane. | Pregled vseh zaslonov. |

### 3.1 Osebni podatki in dovoljenja

| Podatek ali dovoljenje | Zakaj ga potrebujemo | Kdaj ga zahtevamo | Kje je shranjen |
|---|---|---|---|
| Ime in spol | Pozdrav in pravilna slovnična oblika (Pozdravljen / Pozdravljena). | Ob prvem zagonu, na zaslonu Začnimo s tabo. Uporabnik ju lahko pozneje spremeni v Nastavitvah. | Samo na napravi, v `SharedPreferences`. Vključena v izvoz. |
| Finančni vnosi (transakcije, naročnine, varčevanje, kategorije) | Osnovna funkcionalnost aplikacije. | Ko jih uporabnik vnese. | Samo na napravi, v `SharedPreferences`. Vključeni v izvoz. |
| Dostop do datoteke za izvoz in uvoz | Varnostna kopija podatkov. | Šele ko uporabnik pritisne Izvozi ali Uvozi. Datoteko izbere uporabnik v sistemskem izbirniku, aplikacija ne dobi trajnega dostopa do shrambe. | Datoteko shrani uporabnik na mesto po svoji izbiri. |
| Dovoljenja | Aplikacija ne zahteva nobenega (ne interneta, lokacije, kamere ali obvestil). | | |

Opomba: če je v manifestu privzeto vklopljen `android:allowBackup`, lahko Android podatke aplikacije kopira v uporabnikov Google račun. Zaslon Zasebnost to navaja. ‹Preverite vrednost v `AndroidManifest.xml`.›

### 3.2 Znane omejitve

- Pomožni gumbi (Nastavitve, izbira meseca, Obnovi) in izbirni gumbi (npr. Mesečna / Letna, 0 € … 200 €) so visoki približno 40 dp, torej manj od priporočenih 48 dp.
- Plačila naročnin so izračunana, ne shranjena. Posameznega plačila ni mogoče izbrisati: izbris plačila med transakcijami izbriše celo naročnino.
- Aplikacija deluje na eni napravi, podatkov ne sinhronizira.

---

## 4. Uporabniški vmesnik

### 4.1 Tok zaslonov

```mermaid
flowchart LR
    ZAG[Zagon] -->|prvi zagon| DOB[Dobrodošlica]
    ZAG -->|profil že obstaja| DOM[Domov]
    DOB -->|Nadaljuj| IME[Vnos imena in spola]
    IME -->|Nadaljuj| DOM
    DOM <-->|zavihek| NAR[Naročnine]
    DOM <-->|zavihek| VAR[Varčevanje]
    NAR <-->|zavihek| VAR
    DOM -->|Dodaj transakcijo| VRS[Izbira vrste]
    VRS -->|Prihodek ali Odhodek| TX[Dodaj ali uredi transakcijo]
    TX -->|Shrani| DOM
    DOM -->|Poglej vse| VSE[Vse transakcije]
    VSE -->|drži vnos| TX
    NAR -->|Dodaj naročnino| NS[Dodaj ali uredi naročnino]
    NAR -->|drži naročnino| NS
    DOM -->|Nastavitve| NAS[Nastavitve]
    NAS --> PROF[Uredi profil]
    NAS --> KAT[Kategorije]
    NAS --> ZAS[Zasebnost]
    NAS -->|Izbriši vse podatke| DOB
```

Nastavitve so dosegljive z vsakega od treh zavihkov (Domov, Naročnine, Varčevanje).

### 4.2 Zasloni

Posnetke zaslonov shranite v `docs/img/` pod imeni, ki so navedena spodaj.

#### Zaganski zaslon

![Zaganski zaslon](img/zagon.png)

Temno zelena površina z napisom NUMO, ki se po 1,2 s mehko razblini v naslednji zaslon. **Pokriva:** US-01

#### Dobrodošlica

![Dobrodošlica](img/dobrodoslica.png)

Zelena kartica z valovitimi črtami, naslov »Tvoj *denar*. Jasen pregled.« in gumb Nadaljuj. **Pokriva:** US-01

#### Vnos imena in spola (Začnimo s tabo)

![Vnos imena](img/ime.png)

Polje Ime s števcem znakov, izbira Moški / Ženska, gumb Nadaljuj, ki je aktiven šele pri veljavnem imenu in izbranem spolu. **Pokriva:** US-01

#### Domov

![Domov](img/domov.png)

Pozdrav, izbirnik meseca in Nastavitve. Kartica Stanje (temno zelena ali bordo), kartici Prihodki in Odhodki ena ob drugi, vrstica Varčevanje, zadnje tri transakcije s povezavo Poglej vse, razdelek Prihajajoče naročnine in gumb Dodaj transakcijo. **Pokriva:** US-03, US-05, US-06, US-09

#### Izbirnik meseca

![Izbirnik meseca](img/izbirnik-meseca.png)

Okno z letom in puščicama ter mrežo vseh 12 mesecev, gumb Tekoči mesec. **Pokriva:** US-03

#### Izbira vrste transakcije

![Izbira vrste](img/izbira-vrste.png)

Spodnji list z dvema karticama: zeleni Prihodek in bordo Odhodek. **Pokriva:** US-02

#### Dodaj / uredi prihodek ali odhodek

![Dodaj odhodek](img/dodaj-odhodek.png)

Velika barvna kartica za znesek (zelena za prihodek, bordo za odhodek), datum (izbirnik datuma), kategorija s povezavo Nova kategorija, opomba in gumb Shrani. **Pokriva:** US-02, US-05, US-07

#### Vse transakcije

![Vse transakcije](img/vse-transakcije.png)

Filtri Vse / Prihodki / Odhodki in seznam izbranega meseca. Držanje odpre urejanje, podrs v levo izbris. **Pokriva:** US-04, US-05, US-06

#### Naročnine

![Naročnine](img/narocnine.png)

Bordo kartica s skupnim stroškom meseca, zložljiva kartica Naslednja plačila, seznam aktivnih naročnin in zložljiv razdelek Prekinjene naročnine. **Pokriva:** US-09, US-10, US-11

#### Dodaj / uredi naročnino

![Dodaj naročnino](img/dodaj-narocnino.png)

Kartica za znesek, ime, pogostost (Mesečna / Letna), datum prvega plačila. Pri urejanju še polje Nov znesek velja od in gumb Prekini naročnino ali Obnovi naročnino. **Pokriva:** US-08, US-10, US-11

#### Varčevanje

![Varčevanje](img/varcevanje.png)

Kartica Trenutni prihranki, nastavitev zneska za izbrani mesec (puščici in izbirnik meseca, hitre izbire 0–200 €, Kopiraj iz prejšnjega meseca), stikalo Odštej varčevanje od stanja in seznam Prihranki po mesecih z izbiro leta in vrstico Skupaj. **Pokriva:** US-12, US-13

#### Nastavitve

![Nastavitve](img/nastavitve.png)

Profil, Kategorije prihodkov in odhodkov ter razdelek Podatki z Zasebnost, Izvozi, Uvozi in Izbriši vse podatke. **Pokriva:** US-14, US-15, US-16

#### Uredi profil

![Uredi profil](img/uredi-profil.png)

Ime in spol, gumb Shrani. **Pokriva:** US-01

#### Kategorije prihodkov / odhodkov

![Kategorije](img/kategorije.png)

Seznam kategorij s podrsom za izbris in gumb Nova kategorija. **Pokriva:** US-07

#### Zasebnost

![Zasebnost](img/zasebnost.png)

Pet kartic z informacijami o hrambi podatkov in pravicah uporabnika. **Pokriva:** US-16

---

## 5. Arhitektura

### 5.1 Kontekst (C4, raven 1)

```mermaid
flowchart TB
    U([Uporabnik]) -->|beleži prihodke, odhodke, naročnine in varčevanje| APP["Numo<br/>Android aplikacija"]
    APP -->|"izvoz in uvoz datoteke JSON"| FS["Sistemski izbirnik datotek<br/>(Storage Access Framework)"]
```

### 5.2 Vsebniki (C4, raven 2)

Razdelek ne velja: aplikacija nima strežnika ali zunanjih storitev, vsi podatki so v lokalni shrambi na napravi.

### 5.3 Plasti aplikacije

```mermaid
flowchart LR
    UI["Zasloni (Jetpack Compose)<br/>Home, Subscriptions, Savings, Settings ..."] --> VM["MainViewModel<br/>stanje in poslovna pravila"]
    VM --> ST["Storage<br/>(repozitorij)"]
    ST --> L[("SharedPreferences<br/>zapisi JSON")]
    VM --> M["Models in Helpers<br/>domenska pravila, zapis zneskov"]
```

**Uporabniški vmesnik** so funkcije Jetpack Compose (Material 3) z lastno temo (pisava Inter, barvna paleta, valovite črte, izrisane s Canvasom). Navigacije ne izvaja knjižnica: `MainActivity` hrani sklad zaslonov (`sealed interface Overlay`) in tri zavihke. **MainViewModel** (`AndroidViewModel`) drži stanje v `SnapshotStateList` in `SnapshotStateMap`, zato se zasloni osvežijo ob vsaki spremembi, in vsebuje izračune (transakcije skupaj s plačili naročnin, prihranki po mesecih, izvoz in uvoz). **Storage** je repozitorij, ki bere in piše zapise JSON v `SharedPreferences` (`org.json`). **Models** vsebuje podatkovne razrede in pravila naročnin (`java.time`). Za izbiro datoteke pri izvozu in uvozu se uporablja Activity Result API (`CreateDocument`, `OpenDocument`).

---

## 6. Podatkovni model

```mermaid
erDiagram
    TRANSACTION {
        string id PK
        float amount
        boolean isIncome
        string category
        string note
        date date
        int createdAt
    }
    SUBSCRIPTION ||--o{ AMOUNT_CHANGE : "ima spremembe zneska"
    SUBSCRIPTION ||--o{ PAUSE : "ima prekinitve"
    SUBSCRIPTION {
        string id PK
        string name
        float amount
        string period
        date firstPayment
    }
    AMOUNT_CHANGE {
        date from
        float amount
    }
    PAUSE {
        date from
        date to
    }
    SAVING_GOAL {
        string month PK
        float amount
    }
    CATEGORY {
        string name PK
        string kind
    }
    CATEGORY ||--o{ TRANSACTION : "po imenu"
```

Transakcija se na kategorijo sklicuje po imenu (ne po tujem ključu), zato izbris kategorije ne spremeni obstoječih transakcij.

### Transaction

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| id | string (UUID) | da | Enolična oznaka. |
| amount | float | da | Znesek v evrih, večji od 0. |
| isIncome | boolean | da | `true` za prihodek, `false` za odhodek. |
| category | string | da | Ime kategorije. |
| note | string | da | Opomba, lahko prazna. |
| date | date (ISO) | da | Datum transakcije. |
| createdAt | int (ms) | ne | Čas vnosa, za razvrščanje pri istem datumu. Starejši vnosi nimajo vrednosti (0). |

### Subscription

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| id | string (UUID) | da | Enolična oznaka. |
| name | string | da | Ime naročnine. |
| amount | float | da | Začetni znesek (ob prvem plačilu). |
| period | string | da | `MONTHLY` ali `YEARLY`. |
| firstPayment | date | da | Datum prvega plačila; plačila se štejejo od tega meseca naprej. |
| changes | seznam AmountChange | ne | Spremembe zneska. |
| pauses | seznam Pause | ne | Obdobja prekinitve. |

### AmountChange

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| from | date | da | Prvi dan meseca, od katerega velja nov znesek. |
| amount | float | da | Nov znesek. |

### Pause

| Atribut | Tip | Obvezen | Opis |
|---|---|---|---|
| from | date | da | Prvi dan prekinitve (vključno). |
| to | date | ne | Konec prekinitve (izključno). Prazno pomeni, da prekinitev traja. |

### SAVING_GOAL, CATEGORY in nastavitve

| Podatek | Tip | Opis |
|---|---|---|
| `savings` | objekt `{ "YYYY-MM": znesek }` | Mesečni cilj varčevanja za posamezni mesec. |
| `expenseCats`, `incomeCats` | seznama nizov | Kategorije odhodkov in prihodkov. Privzete so Hrana, Prevoz, Položnice, Zabava, Zdravje, Nakupi, Drugo oziroma Plača, Honorar, Povračilo, Darilo, Drugo. |
| `name`, `gender` | niz, `MALE` / `FEMALE` | Profil uporabnika. |
| `onboarded` | boolean | Ali je uporabnik že opravil uvodne zaslone. |
| `deductSaving` | boolean | Ali se varčevanje odšteje od stanja (privzeto da). |

**Ni shranjeno, izračuna se sproti:** plačila naročnin, stanje meseca, skupni stroški naročnin, dejansko privarčevano in trenutni prihranki.

**Hramba:** samo na napravi, v datoteki `SharedPreferences` z imenom `numo` (`MODE_PRIVATE`). Podatki so zapisani kot JSON pod ključi `transactions`, `subscriptions`, `savings`, `expenseCats`, `incomeCats`, `name`, `gender`, `onboarded`, `deductSaving`. Starejši ključi (`saving`, `categories`, `incomeCategories`, `recurringSaving`, `savingsExpanded`) se uporabljajo samo za prenos podatkov iz prejšnjih različic. Ker aplikacija nima strežnika, konfliktov ni. Uvoz zamenja vse obstoječe podatke.

**Primer izvožene datoteke:**

```json
{
  "app": "numo",
  "version": 1,
  "exportedAt": "2026-12-26",
  "name": "Gašper",
  "gender": "MALE",
  "deductSaving": true,
  "transactions": [
    { "id": "…", "amount": 42.8, "isIncome": false, "category": "Hrana",
      "note": "Mercator", "date": "2026-12-15", "createdAt": 1766500000000 }
  ],
  "subscriptions": [
    { "id": "…", "name": "Netflix", "amount": 20.0, "period": "MONTHLY",
      "first": "2026-04-18",
      "changes": [ { "from": "2026-08-01", "amount": 25.0 } ],
      "pauses": [] }
  ],
  "savings": { "2026-12": 150.0 },
  "expenseCats": ["Hrana", "Prevoz", "Položnice", "Zabava", "Zdravje", "Nakupi", "Drugo"],
  "incomeCats": ["Plača", "Honorar", "Povračilo", "Darilo", "Drugo"]
}
```

---

## 7. Zunanji vmesniki

Aplikacija ne uporablja zunanjega API-ja ali strežnika. Edina povezava z okoljem so API-ji naprave.

### API-ji naprave

| API | Dovoljenje | Za kaj |
|---|---|---|
| Storage Access Framework (`CreateDocument`, `OpenDocument`) | brez | Uporabnik izbere, kam se izvozi datoteka JSON in katera datoteka se uvozi. |
| `SharedPreferences` | brez | Lokalna shramba podatkov aplikacije. |
| Predpomnilnik aplikacije (`cacheDir`) | brez | Počisti se ob izbrisu vseh podatkov. |

---

## 8. Dinamika

### 8.1 Dodajanje odhodka

```mermaid
sequenceDiagram
    actor U as Uporabnik
    participant UI as Zaslon Dodaj odhodek
    participant VM as MainViewModel
    participant ST as Storage
    U->>UI: vpiše števke zneska, izbere kategorijo in datum
    alt znesek 0 ali kategorija ni izbrana
        UI-->>U: gumb Shrani je onemogočen
    else veljaven vnos
        U->>UI: pritisne Shrani odhodek
        UI->>VM: addTransaction
        VM->>ST: saveTransactions
        ST-->>VM: zapisano v SharedPreferences
        VM-->>UI: seznam transakcij je posodobljen
        UI-->>U: vrne se na Domov, nov vnos je na vrhu
    end
```

### 8.2 Pregled meseca z naročninami

```mermaid
sequenceDiagram
    actor U as Uporabnik
    participant UI as Zaslon Domov
    participant VM as MainViewModel
    participant S as Subscription
    U->>UI: odpre Domov ali zamenja mesec
    UI->>VM: transactionsWithSubs za izbrani mesec
    VM->>VM: transactionsFor, ročni vnosi meseca
    loop vsaka naročnina
        VM->>S: paymentIn za mesec
        alt plačila ni, mesec je pred prvim plačilom ali je naročnina prekinjena
            S-->>VM: ni plačila
        else datum plačila je danes ali mimo
            S-->>VM: datum plačila
            VM->>S: amountOn za ta datum
            S-->>VM: znesek, ki je takrat veljal
        end
    end
    VM-->>UI: seznam, razvrščen po datumu in času vnosa
    UI-->>U: stanje, prihodki, odhodki in zadnje transakcije
```

### 8.3 Izvoz in uvoz podatkov

```mermaid
sequenceDiagram
    actor U as Uporabnik
    participant N as Zaslon Nastavitve
    participant SAF as Izbirnik datotek
    participant VM as MainViewModel
    participant ST as Storage
    U->>N: Izvozi podatke
    N->>SAF: CreateDocument
    SAF-->>N: izbrano mesto
    N->>VM: exportJson
    VM->>ST: exportAll
    ST-->>N: besedilo JSON, zapisano v datoteko
    N-->>U: Podatki so izvoženi
    U->>N: Uvozi podatke
    N->>SAF: OpenDocument
    SAF-->>N: izbrana datoteka
    N->>VM: isValidBackup
    alt datoteka ni veljavna kopija
        N-->>U: Datoteka ni veljavna kopija aplikacije Numo
    else veljavna
        N-->>U: okno Uvozim podatke
        U->>N: potrdi
        N->>VM: importJson
        VM->>ST: importAll, zapis vseh ključev
        ST-->>VM: uspeh
        VM->>VM: ponovno naloži stanje iz shrambe
        N-->>U: Podatki so uvoženi
    end
```

### 8.4 Stanja: naročnina

```mermaid
stateDiagram-v2
    [*] --> Aktivna : dodajanje naročnine
    Aktivna --> Prekinjena : Prekini naročnino, velja od jutri
    Prekinjena --> Aktivna : Obnovi naročnino
    Aktivna --> [*] : izbris
    Prekinjena --> [*] : izbris
```

### 8.4.1 Stanja: aplikacija

```mermaid
stateDiagram-v2
    [*] --> PrviZagon
    PrviZagon --> Uporaba : vnos imena in spola
    Uporaba --> PrviZagon : Izbriši vse podatke
```

### 8.5 Algoritmi

#### Vnos zneska kot v spletni banki

- **Vhod:** niz znakov v polju (poljubni znaki, tudi števke).
- **Izhod:** znesek v centih (`Long`), prikazan kot evri na dve decimalki.
- **Pravilo:** obdržijo se samo števke, vodilne ničle se odstranijo, števke se preberejo kot centi. Zapis ima največ 9 števk, daljši vnos se zavrne.
- **Robni primeri:** prazno polje ali same ničle pomenijo 0 centov (polje je prazno), znaka za minus ni mogoče vnesti.
- **Primer:** števke 3, 0, 2 dajo 3 → 0,03 €, 30 → 0,30 €, 302 → 3,02 €. Vnos 0057 da 57 centov, torej 0,57 €. Brisanje zadnje števke iz 3,02 € da 0,30 €.

#### Datum plačila naročnine v mesecu

- **Vhod:** naročnina (obdobje, datum prvega plačila, prekinitve), mesec.
- **Izhod:** datum plačila ali nič.
- **Pravilo:** če je mesec pred mesecem prvega plačila, plačila ni. Dan v mesecu je dan prvega plačila, omejen na dolžino meseca. Pri letni naročnini plačilo obstaja samo v mesecu prvega plačila. Če datum pade v obdobje prekinitve (od vključno do izključno), plačila ni.
- **Robni primeri:** prvo plačilo 31. 1. pri mesečni naročnini da 28. 2. (običajno leto), 31. 3., 30. 4. Plačilo se v seznamu pojavi šele, ko je datum danes ali že mimo.
- **Primer:** Netflix, prvo plačilo 18. 4. 2026, mesečno: plačilo v juliju je 18. 7. 2026, v marcu 2026 ga ni.

#### Naslednje plačilo

- **Vhod:** naročnina, današnji datum.
- **Izhod:** prvi datum plačila po današnjem dnevu.
- **Pravilo:** začne se pri datumu prvega plačila in se premika za mesec (ali leto) od prvega plačila, dokler datum ni strogo po današnjem dnevu.
- **Robni primeri:** plačilo na današnji dan velja za plačano, zato je naslednje plačilo naslednje obdobje. Če je prvo plačilo v prihodnosti, je to naslednje plačilo.
- **Primer:** mesečno, prvo plačilo 18. 12. 2026, danes 18. 12. 2026: naslednje plačilo je 18. 1. 2027. Danes 17. 12. 2026: 18. 12. 2026.

#### Znesek plačila naročnine

- **Vhod:** naročnina z začetnim zneskom in spremembami, datum plačila.
- **Izhod:** znesek v evrih.
- **Pravilo:** izbere se zadnja sprememba, katere datum je enak ali pred datumom plačila. Če je ni, velja začetni znesek.
- **Robni primeri:** sprememba za mesec prvega plačila ali prej popravi začetni znesek.
- **Primer:** začetni znesek 20 €, sprememba od 1. 8. 2026 na 25 €: plačilo 18. 7. 2026 je 20 €, plačilo 18. 8. 2026 je 25 €.

#### Skupni mesečni strošek naročnin

- **Vhod:** vse naročnine, izbrani mesec.
- **Izhod:** vsota v evrih.
- **Pravilo:** seštejejo se zneski plačil, ki zapadejo v izbranem mesecu (prekinjenih mesecev ni). Mesečne naročnine štejejo vsak mesec od prvega plačila naprej, letne v celoti v mesecu plačila.
- **Primer:** 15,49 € + 2,99 € mesečno in letna 131,88 € v juniju: december 18,48 €, junij 150,36 €.

#### Stanje meseca

- **Vhod:** transakcije meseca s plačanimi naročninami, varčevanje meseca, stikalo odštevanja.
- **Izhod:** stanje v evrih.
- **Pravilo:** stanje = prihodki − odhodki − (varčevanje, če je odštevanje vklopljeno).
- **Robni primeri:** rezultat je lahko negativen, kartica je takrat temnejša bordo.
- **Primer:** 2.450,00 − 1.327,34 − 412,66 = 710,00 €.

#### Dejansko privarčevano in trenutni prihranki

- **Vhod:** mesečni cilj, prihodki in odhodki meseca, stikalo odštevanja.
- **Izhod:** dejansko privarčevano za mesec, trenutni prihranki kot vsota po mesecih.
- **Pravilo:** če je odštevanje izklopljeno ali mesec nima nobene transakcije, se šteje celoten cilj. Sicer se šteje razlika prihodkov in odhodkov, omejena na interval od 0 do cilja. Trenutni prihranki so vsota po mesecih od prvega meseca z ciljem do tekočega meseca.
- **Robni primeri:** meseci s ciljem 0 se ne vključijo v seznam.
- **Primer:** cilj 150 €: ostane 100 € → 100 €. Ostane −300 € → 0 €. Ostane 1.000 € → 150 €.

---

## 9. Sledljivost

Stanje »v delu« pomeni, da je zgodba v kodi izvedena, scenariji pa še niso vsi ročno preverjeni. Po testu se spremeni v »narejeno«.

| Zgodba | Prioriteta | Zasloni | Preverjanje | Stanje |
|---|---|---|---|---|
| US-01 | Must | Dobrodošlica, Vnos imena, Domov | ročni test po scenarijih | v delu |
| US-02 | Must | Domov, Izbira vrste, Dodaj prihodek ali odhodek | ročni test po scenarijih | v delu |
| US-03 | Must | Domov, Izbirnik meseca | ročni test po scenarijih | v delu |
| US-04 | Should | Vse transakcije | ročni test po scenarijih | v delu |
| US-05 | Should | Domov, Vse transakcije, Uredi transakcijo | ročni test po scenarijih | v delu |
| US-06 | Should | Domov, Vse transakcije | ročni test po scenarijih | v delu |
| US-07 | Should | Nastavitve, Kategorije, Dodaj transakcijo | ročni test po scenarijih | v delu |
| US-08 | Must | Naročnine, Dodaj naročnino | ročni test po scenarijih | v delu |
| US-09 | Must | Naročnine, Domov | ročni test po scenarijih | v delu |
| US-10 | Should | Naročnine, Uredi naročnino | ročni test po scenarijih | v delu |
| US-11 | Should | Naročnine, Uredi naročnino | ročni test po scenarijih | v delu |
| US-12 | Must | Varčevanje, Domov | ročni test po scenarijih | v delu |
| US-13 | Should | Varčevanje | ročni test po scenarijih | v delu |
| US-14 | Should | Nastavitve | ročni test po scenarijih | v delu |
| US-15 | Should | Nastavitve, Dobrodošlica | ročni test po scenarijih | v delu |
| US-16 | Could | Nastavitve, Zasebnost | demonstracija na zagovoru | v delu |

---

## 10. Zgodovina sprememb

| Različica | Datum | Spremembe |
|---|---|---|
| 0.1 | 26. 12. 2026 | Prva različica |
