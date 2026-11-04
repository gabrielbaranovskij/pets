# PetCare: visi reikalavimai (šaltinis: dėstytoja)

Stekas (dėstytojos šablonas): Java 21, Maven, JavaFX 21 + FXML, Hibernate 6 / JPA, MySQL (localhost:3306), Lombok.
Darbo būdas: mažais žingsniais; kiekvienas punktas atliekamas, vartotojas patikrina.
Pažymėk `[x]`, kai punktas atliktas ir vartotojo patvirtintas.

## LAB1 (klasės + GUI), iš viso 10 balų (padaryta: kodas + testai su H2; su tikru MySQL dar neišbandyta)

Pastaba: detalesni GUI ir DB reikalavimai bus patikslinti vėliau.

- [x] 1. Suprojektuoti sistemos klasių diagramą pagal OOP principus, kad paprastai būtų galima kurti ir valdyti visus objektus. [2 b.]
- [x] 2. Aprašyti visas klases su tinkamais kintamaisiais ir tipais. Klasės susijusios (pageidautina kompozicija ar agregacija). [1 b.]
- Kiekvienai klasei realizuoti CRUD: C (kūrimas / sudedamojo objekto pridėjimas), R (duomenų gavimas), U (atnaujinimas), D (šalinimas: ne tiek objekto naikinimas, kiek jį sudarančių objektų šalinimas). Vartotojas turi galėti valdyti (CRUD) VISUS sistemos objektus.
- GUI išvaizda laisva, bet turi būti:
  - [ ] 3. Vienas pagrindinis langas + bent 1 iššokantis (perspėjimo/klaidos pranešimas, spalvos ar failo dialogas) + 1 papildomas langas. [1 b.]
  - [ ] 4. Meniu arba tab'ų juosta atskirų sistemos dalių valdymui. [1 b.]
  - [ ] 5. Standartiniai elementai: įvedimo laukai, mygtukai ir pan. [1 b.]
  - [ ] 6. Sudėtingesni elementai: lentelė, pasirinkimų sąrašas (su duomenimis iš sistemos, ne statiniai). [1 b.]
  - [ ] 7. Duomenų įvedimo kontrolė ir klaidų pranešimai. [1 b.]
  - [ ] 8. CRUD funkcionalumas GUI. [2 b.]

## LAB2 (DB logika), iš viso 10 balų

Turint GUI, kiekvienai klasei realizuoti backend CRUD (apibrėžimas kaip LAB1). Vartotojas valdo visus objektus.

- [x] 1. Prisijungimas prie DB ir atsijungimas. [1.25 b.]
- [x] 2. Duomenų gavimas iš DB (pilnas ir filtruotas). [1.25 b.]
- [x] 3. Duomenų įrašymas į DB. [2.5 b.]
- [x] 4. Duomenų šalinimas iš DB. [2.5 b.]
- [x] 5. Duomenų redagavimas DB. [2.5 b.]

Svarbu: maksimumui reikia CRUD VISOMS klasėms. Taškai proporcingi: pvz. 7 klasės, create padarytas 3 klasėms = 2.5/7*3 = 1.07 b.

## KURSINIS DARBAS: tema „PetCare“ (galima keisti, bet sudėtingumas ne mažesnis)

Sistema, kurioje gyvūnų savininkai registruoja augintinius, ieško priežiūros paslaugų, jas rezervuoja, susirašinėja su teikėjais ir palieka atsiliepimus. Teikėjai valdo paslaugas, darbo laiką, rezervacijas. Administratoriai prižiūri sistemą.

1. [0.5] Sistemą sudaro:
   - Desktop programa administratoriams ir paslaugų įmonių vadovams. Paslaugos labai įvairios: veterinarijos klinika, priežiūros salonai, gyvūnų „auklės“ ir pan.
   - Web backend su REST API Android programėlei.
   - Android programėlė gyvūnų savininkams ir prižiūrėtojams.
   - Bendra reliacinė DB. Desktop ir web backend jungiasi per Hibernate/JPA.
2. [0.25] Autentifikacija pagal prisijungimo vardą ir slaptažodį. Slaptažodis DB tik kaip hash (pvz. BCrypt).
3. [0.25] Kiekvienas vartotojas mato tik savo rolei reikalingus duomenis:
   - paprastas vartotojas nemato kitų rezervacijų ar asmeninės info;
   - teikėjas mato tik jam ar jo įmonei priklausančias rezervacijas;
   - užblokuotas vartotojas negali prisijungti ar kurti rezervacijų.
4. [0.5] Bent keturi vartotojų tipai: gyvūno savininkas (registruoja gyvūnus, užsako); gyvūnų prižiūrėtojas (vykdo paslaugas); paslaugų įmonės vadovas (valdo paslaugas, darbuotojus, rezervacijas); administratorius (prižiūri sistemą).
5. [0.5] Administratorius mato visus duomenis ir turi visas CRUD operacijas.
6. [1] Paslaugų paieška ir filtravimas. Savininkai ieško bent pagal: paslaugos tipą; kainos intervalą; miestą arba atstumą; datą ir laiką; gyvūno rūšį; gyvūno dydį; paslaugos trukmę; teikėjo įvertinimą; teikimo vietą; prieinamumą. Rikiavimas: kaina, atstumas, įvertinimas arba populiarumas.
7. [1] Įmonės vadovas gali: sukurti paslaugą; redaguoti info; keisti kainą; nustatyti, kokiems gyvūnams teikiama; priskirti prižiūrėtojus; nustatyti darbo laiką; pažymėti laikinai neteikiamą; peržiūrėti rezervacijų istoriją. Paslaugos NEGALIMA pašalinti, jei turi aktyvių ar istorinių rezervacijų: tik pažymima kaip neaktyvi.
8. [1] Kalendorius, rodantis laisvus laikus. Prižiūrėtojai/vadovai nustato: darbo dienas; darbo valandas; pertraukas; atostogų laikotarpius; laiką, kai paslaugos neteikiamos; didžiausią vienu metu prižiūrimų gyvūnų skaičių.
9. [0.25] Rezervacijos turi būsenas ir jos kinta.
10. [1] Susirašinėjimas prie rezervacijos: savininkas, priskirtas prižiūrėtojas, įmonės vadovas. Žinutė turi: siuntėją, gavėją arba rezervaciją, tekstą, išsiuntimo laiką, perskaitymo laiką, redagavimo būseną. Neperskaitytos vizualiai išskirtos.
11. [0.5] Vykdydamas paslaugą prižiūrėtojas gali: pažymėti pradžios ir pabaigos laiką; pridėti atliktų veiksmų aprašymą; pridėti gyvūno nuotraukų; vedžiojimo atveju įrašyti nueitą atstumą; pažymėti, ar gyvūnas pamaitintas; užregistruoti incidentą/problemą.
12. [0.5] Po užbaigtos rezervacijos: klientas vertina prižiūrėtoją arba įmonę; prižiūrėtojas vertina klientą ir gyvūno elgesį; vertinimas 1-5; galimas tekstinis komentaras; vienas dalyvis = vienas atsiliepimas tai pačiai rezervacijai; atsiliepimą galima tik dalyvavus įvykdytoje rezervacijoje. Bendras įvertinimas skaičiuojamas iš visų AKTYVIŲ atsiliepimų.
13. [1] Prie teikėjo profilio viešas klausimas/komentaras. Teikėjas ir kiti vartotojai gali atsakyti; atsakymai gali turėti atsakymų; gylis neribotas. Rekursinis ryšys per nuorodą į tėvinį komentarą. Savininkas redaguoja savo komentarą. Administratorius šalina netinkamus.

Tarpinis atsikaitymas: tema turi tikti tarpinio atsikaitymo užduotims (LAB1/LAB2 sudaro dalį kursinio).
