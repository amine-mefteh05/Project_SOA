# Base de données ParkSmart AI

## Scripts

| Fichier | Contenu |
|---|---|
| `schema.sql` | Création de la base `parksmart` (utf8mb4), des 5 tables, clés, contraintes `CHECK`, index et de la vue `v_reservation_details` |
| `seed.sql` | Données de démonstration : 8 utilisateurs, 8 parkings (Sfax + Tunis), 134 places, 88 réservations, 77 tickets |

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p parksmart < database/seed.sql
```
Sous Windows : `setup-database.cmd root` (détecte `mysql` du PATH ou celui de XAMPP).

## Modèle relationnel

```mermaid
erDiagram
    USERS ||--o{ RESERVATION : effectue
    PARKING ||--|{ PARKING_SPOT : possede
    PARKING_SPOT ||--o{ RESERVATION : concerne
    RESERVATION ||--o| TICKET : genere
    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash "BCrypt"
        varchar role "ADMIN ou DRIVER"
        boolean active
    }
    PARKING {
        bigint id PK
        varchar code UK "PARK001"
        varchar city
        varchar zone
        decimal hourly_rate
        decimal daily_rate
    }
    PARKING_SPOT {
        bigint id PK
        bigint parking_id FK
        varchar code "unique par parking"
        varchar type "STANDARD COMPACT ELECTRIQUE PMR"
        varchar status "EN_SERVICE HORS_SERVICE"
    }
    RESERVATION {
        bigint id PK
        varchar reference UK "RES000001"
        bigint user_id FK
        bigint spot_id FK
        datetime start_time
        datetime end_time
        int duration_hours "1 a 72"
        decimal price
        varchar status "CONFIRMEE ANNULEE TERMINEE"
        int version "verrou optimiste"
    }
    TICKET {
        bigint id PK
        varchar ticket_number UK
        bigint reservation_id FK
        varchar qr_token UK
        datetime valid_until
    }
```

## Contraintes et index importants

* `uk_users_email`, `uk_parking_code`, `uk_spot_parking_code (parking_id, code)`, `uk_reservation_reference`,
  `uk_ticket_reservation` (1 ticket par réservation), `uk_ticket_qr_token`.
* `ck_reservation_period (end_time > start_time)`, `ck_reservation_duration (1..72)`,
  `ck_parking_rates (daily_rate >= hourly_rate)`, `ck_users_role`, `ck_spot_type`, `ck_spot_status`, `ck_reservation_status`.
* `fk_spot_parking ON DELETE CASCADE` (les places suivent leur parking) ; `fk_reservation_*` sans cascade :
  on ne supprime pas l'historique (l'API renvoie 409 et propose la désactivation).
* `idx_reservation_spot_period (spot_id, status, start_time, end_time)` : index de la requête de détection
  des chevauchements (règle métier n°4).

## Données de démonstration

* Les dates sont **relatives à `NOW()`** (variable `@h0` = heure pleine courante) : réservations passées
  (`TERMINEE`), en cours et à venir (`CONFIRMEE`), annulées (`ANNULEE`). Rechargez `seed.sql` juste avant
  une démonstration.
* Les prix sont calculés avec **exactement** la règle de `PricingService` (tarif horaire, plafond journalier,
  coefficient du type de place).
* Mots de passe : `Admin@2026` (administrateur), `Driver@2026` (conducteurs), stockés **hachés** avec BCrypt.
* Identifiants utilisés par les tests SoapUI : réservation `5` (confirmée) et `82` (annulée).

## Requêtes utiles pour la démonstration

```sql
USE parksmart;
SELECT * FROM v_reservation_details ORDER BY start_time DESC LIMIT 10;
SELECT status, COUNT(*) FROM reservation GROUP BY status;
-- Détection d'un chevauchement (même logique que ReservationRepository.findOverlapping)
SELECT * FROM reservation WHERE spot_id = 12 AND status = 'CONFIRMEE'
  AND start_time < '2026-12-24 13:00:00' AND end_time > '2026-12-24 10:00:00';
```
