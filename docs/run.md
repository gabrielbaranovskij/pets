# PetCare: kaip paleisti

## 1. Reikalavimai
- JDK 21 arba naujesnis (projektas kompiliuojamas į Java 21; veikia ir su JDK 25).
- MySQL serveris (XAMPP arba MySQL Server), kuris veikia `localhost:3306`.
- Maven diegti nereikia: naudojamas projekto `./mvnw` (Windows: `mvnw.cmd`).

## 2. MySQL
- XAMPP: atidaryti XAMPP Control Panel ir paspausti **Start** ties MySQL.
- MySQL Server: įdiegti ir paleisti paslaugą (Windows: Services -> MySQL -> Start).
- Duomenų bazės kurti rankiniu būdu nereikia. `persistence.xml` naudoja:
  - URL: `jdbc:mysql://localhost:3306/PetCareJpa?createDatabaseIfNotExist=true` (DB `PetCareJpa` sukuriama automatiškai)
  - vartotojas: `root`
  - slaptažodis: tuščias
  - `hibernate.hbm2ddl.auto=update`: lentelės sukuriamos / papildomos pačios.
- Kitas vartotojas ar slaptažodis: keisti `src/main/resources/META-INF/persistence.xml`.

## 3. Paleidimas
- IntelliJ: atidaryti `desktop/` kaip Maven projektą, paleisti `com.petcare.desktop.Launcher` (turi `main`).
- Komandinė eilutė:
  ```
  ./mvnw javafx:run
  ```
- Jei MySQL neveikia, programa parodys klaidos langą "Cannot connect to MySQL at localhost:3306: ..." ir užsidarys.

## 4. Pirmas prisijungimas (demo duomenys)
Jei DB tuščia (nėra nė vieno vartotojo), desktop programa pati sukuria demo duomenis (`logic/DemoData.java`):

| Vartotojas / slaptažodis | Rolė |
|---|---|
| admin / admin | Administratorius |
| manager / manager | Įmonės „Happy Paws“ vadovas |
| caretaker / caretaker | „Happy Paws“ prižiūrėtojas, dirba I-V 09:00-17:00, pertrauka 12:00-13:00, max 2 gyvūnai |
| owner / owner | Savininkas su šunimi „Rex“ (LARGE) ir kate „Murka“ (SMALL) |
| blocked / blocked | Užblokuotas savininkas |

Dar sukuriamos 3 paslaugos (Dog walk 1h, Cat sitting at home, Grooming), viena COMPLETED rezervacija (su žinutėmis, ataskaita, incidentu ir 2 atsiliepimais), viena PENDING rezervacija ir komentarų medis.
Desktop programoje gali prisijungti tik administratorius ir įmonės vadovas (savininkas ir prižiūrėtojas naudoja Android programėlę). Užblokuotas vartotojas neprisijungia.
Demo duomenis sukurti iš naujo: ištrinti DB `PetCareJpa` (pvz. phpMyAdmin) ir vėl paleisti programą.

## 5. Ryšys su DB programoje
Meniu **Data**: `Connect` / `Disconnect` (būsena rodoma apačioje: "Database: connected (...)" arba "Database: disconnected"), `Refresh all`.
Atsijungus skirtukai išjungiami. Kiekvienas skirtukas duomenis perkrauna iš DB, kai jį atidarai.
Filtruotas skaitymas: skirtuke Reservations filtras pagal būseną ir paslaugą vykdomas JPQL užklausa (`CustomHibernate.getReservations`).

## 6. Testai
```
./mvnw test
```
Testai naudoja atmintyje veikiančią H2 DB (MySQL nereikia), 23 testai: CRUD, prisijungimas prie DB, demo duomenys ir prisijungimo taisyklės, laisvų laikų skaičiavimas, rezervacijos būsenų taisyklės, visų FXML užkrovimas ir skirtukų „dūmų“ testas. UI testai praleidžiami, jei nėra ekrano.
