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
- IntelliJ: atidaryti projektą kaip Maven projektą, paleisti `coursework.courseworkprif.Launcher` (turi `main`).
- Komandinė eilutė:
  ```
  ./mvnw javafx:run
  ```
- Jei MySQL neveikia, programa parodys klaidos langą "Cannot connect to MySQL at localhost:3306: ..." ir užsidarys.

## 4. Pirmas prisijungimas
Tuščioje DB sukuriamas administratorius: vartotojas `admin`, slaptažodis `admin`. Prisijungus patartina susikurti tikrus vartotojus (skiltis Users) ir pakeisti `admin` slaptažodį.
Prisijungti gali tik administratoriai ir įmonių vadovai.

## 5. Ryšys su DB programoje
Meniu **Data**: `Connect` / `Disconnect` (būsena rodoma apačioje: "Database: connected (...)" arba "Database: disconnected"), `Refresh all`.
Kiekvienoje lentelėje viršuje yra paieška ir filtrai (tekstas, enum, esybės, taip/ne, kainos intervalas); filtravimas vykdomas DB užklausoje.

## 6. Testai
```
./mvnw test
```
Testai naudoja atmintyje veikiančią H2 DB (MySQL nereikia). UI testai praleidžiami, jei nėra ekrano. Ekrano nuotraukos įrašomos į `target/screens/`.
