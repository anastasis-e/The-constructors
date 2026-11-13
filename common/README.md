# Common

Κοινοί τύποι δεδομένων των REST διεπαφών, που χρησιμοποιούν και τα 4 υποσυστήματα.
Περιέχει **μόνο δεδομένα** (enums, records) και την κοινή ρύθμιση JSON.

Τα ονόματα των πεδίων ορίζουν το JSON που ανταλλάσσουν τα υποσυστήματα (και οι Debuggers),
οπότε πρέπει να ταιριάζουν **ακριβώς** με το [`docs/interfaces.md`](../docs/interfaces.md).
Κάθε αλλαγή εδώ γίνεται με pull request και έγκριση της υπεύθυνης των διεπαφών.

## Περιεχόμενα

Package: `gr.aueb.dmst.constructors.common`

| Τύπος | Είδος | Περιγραφή |
|---|---|---|
| `Direction` | enum | `UP`, `DOWN`, `NONE` |
| `DoorStatus` | enum | `OPEN`, `CLOSED` |
| `ElevatorStatus` | enum | `IDLE`, `MOVING`, `OUT_OF_SERVICE` |
| `ElevatorEventType` | enum | `ARRIVED`, `DOORS_OPENED`, `DOORS_CLOSED`, `PASSENGER_BOARDED`, `PASSENGER_ALIGHTED` |
| `ElevatorInfo` | record | Κατάσταση ανελκυστήρα: γράμμα, όροφος, κατεύθυνση, κατάσταση, πόρτα, επόμενες στάσεις |
| `ElevatorRequest` | record | Αίτημα επιβάτη: από όροφο, προς όροφο |
| `DispatchRequest` | record | Εντολή κεντρικού προς ανελκυστήρα: αίτημα, όροφος παραλαβής, όροφος προορισμού |
| `DispatchResponse` | record | Απάντηση στο τερματικό: αίτημα, γράμμα ανελκυστήρα |
| `ElevatorEvent` | record | Γεγονός για την αξιολόγηση: ανελκυστήρας, τύπος, όροφος, αίτημα, χρονική στιγμή |
| `ElevatorRegistration` | record | Εγγραφή ανελκυστήρα στο κεντρικό: γράμμα, διεύθυνση, αρχική κατάσταση |
| `ElevatorIds` | utility | Έλεγχος ότι το αναγνωριστικό είναι ένα κεφαλαίο λατινικό γράμμα (`A`–`Z`) |
| `Json` | utility | Η κοινή ρύθμιση Jackson: `Json.toJson(...)`, `Json.fromJson(..., Type.class)` |

`IDLE` σημαίνει ακίνητος ανελκυστήρας, `NONE` σημαίνει χωρίς κατεύθυνση.

## Παραδείγματα JSON

`ElevatorRequest` (τερματικό → κεντρικό):
```json
{"fromFloor":3,"toFloor":8}
```

`DispatchResponse` (κεντρικό → τερματικό):
```json
{"requestId":"r-42","elevatorId":"C"}
```

`DispatchRequest` (κεντρικό → ανελκυστήρας):
```json
{"requestId":"r-42","pickupFloor":3,"destinationFloor":8}
```

`ElevatorInfo` (ανελκυστήρας → κεντρικό):
```json
{"elevatorId":"C","currentFloor":4,"direction":"DOWN","status":"MOVING","doorStatus":"CLOSED","nextStops":[2,0]}
```

`ElevatorEvent` (ανελκυστήρας → αξιολόγηση):
```json
{"elevatorId":"A","type":"PASSENGER_BOARDED","floor":3,"requestId":"r-42","timestamp":"2026-11-25T10:15:30Z"}
```

## Κανόνες

- Κάθε record **ελέγχει τα δεδομένα του** στον constructor, οπότε λάθος JSON απορρίπτεται αμέσως.
- Τα **άγνωστα πεδία αγνοούνται** κατά την ανάγνωση, ώστε νεότερες εκδόσεις μηνυμάτων να μη σπάνε τα παλαιότερα υποσυστήματα.
- Οι χρονικές στιγμές γράφονται ως κείμενο ISO-8601 σε UTC.
- Ο έλεγχος ότι ένας όροφος υπάρχει στο κτίριο γίνεται στο **κεντρικό**, που γνωρίζει τη διαμόρφωση.

## Χρήση από άλλο module

Στο `pom.xml` του module, μέσα στο `<dependencies>`:
```xml
<dependency>
  <groupId>gr.theconstructors</groupId>
  <artifactId>common</artifactId>
  <version>${project.version}</version>
</dependency>
```
Το Jackson έρχεται αυτόματα μέσω του `common`.

## Έλεγχοι

```bash
mvn -pl common verify
```

## Υπεύθυνοι

Αναστάσης, με έλεγχο από Μαρία (υπεύθυνη διεπαφών REST).