
# F16 – Gestion des redoublants

**Service :** `notes-service`  
**Package :** `com.eniad.notes.redoublant`  
**Auteur :** CHARROUD Fatima Zahra

---

## 1. Objectif

Permettre à la scolarité de :
- Consulter la liste des étudiants redoublants (par année et filière)
- Identifier les modules à repasser pour chaque étudiant
- Arrêter officiellement la liste après validation définitive des PV
- Publier un événement Kafka pour informer les autres microservices

---

## 2. Règles métier

1. **Redoublant** = année universitaire non validée après la session de rattrapage
2. **Année validée** = S1 **ET** S2 validés
3. Pour chaque semestre :
   - Utiliser le résultat de **session 2** (rattrapage) si l'étudiant a été convoqué
   - Sinon, utiliser le résultat de **session 1** (normale)
4. **VALIDE** et **COMPENSE** → acquis, pas à repasser
5. **NON_VALIDE** et **ELIMINATOIRE** → à repasser
6. La **consultation** ne modifie aucune donnée (read-only)
7. L'**arrêt officiel** est autorisé uniquement si **tous les PV concernés** sont `DEFINITIF`
8. Si au moins un PV n'est pas `DEFINITIF` → **HTTP 409 Conflict**, **aucun événement Kafka**

---

## 3. Endpoints

### 3.1 Consultation

```http
GET /api/notes/redoublants?annee={annee}&filiere={filiere}
```

- **Rôles autorisés :** `SCOLARITE`, `DIRECTION`, `COORDONNATEUR`
- **Réponse :** `200 OK` + liste des `RedoublantDto`
- **Read-only :** aucune modification en base

**Exemple de réponse :**

```json
[
  {
    "numeroEtudiant": "2024001",
    "nom": "Ali",
    "prenom": "Ahmed",
    "anneeUniversitaire": "2025-2026",
    "filiereCode": "GINF",
    "modulesARepasse": [
      {
        "elementCode": "RECH_OPER",
        "semestreCode": "S2",
        "note": 3.00,
        "resultat": "ELIMINATOIRE"
      }
    ]
  }
]
```

### 3.2 Arrêt officiel

```http
POST /api/notes/redoublants/{annee}/arret?filiere={filiere}
```

**Rôle autorisé :** `SCOLARITE` uniquement

**Réponse :**

- `200 OK` : arrêt effectué + événement Kafka publié
- `409 Conflict` : au moins un PV n'est pas `DEFINITIF`
- `409 Conflict` : arrêt déjà effectué
- `404 Not Found` : aucun PV trouvé

**Exemple de réponse 200 :**

```json
{
  "anneeUniversitaire": "2025-2026",
  "filiereCode": "GINF",
  "dateArret": "2026-06-30T10:00:00Z",
  "auteur": "scolarite",
  "nombreRedoublants": 3
}
```

---

## 4. Événement Kafka

- **Topic :** `redoublants-arretes`
- **Producteur :** `notes-service` (F16)
- **Consommateurs :** `inscription-service`, `notification-service`, `document-service`
- **Clé :** `annee-filiere` (ex. `2025-2026-GINF`)
- **Publication :** uniquement après un arrêt officiel réussi

**Schéma :**

```json
{
  "anneeUniversitaire": "2025-2026",
  "filiereCode": "GINF",
  "dateArret": "2026-06-30T10:00:00Z",
  "auteur": "scolarite",
  "redoublants": [ /* liste des RedoublantDto */ ]
}
```

---

## 5. Architecture

```text
RedoublantController
  ├── GET  /api/notes/redoublants
  └── POST /api/notes/redoublants/{annee}/arret
        │
        ▼
RedoublantService
  ├── consulter(annee, filiere)
  └── arreterListe(annee, filiere, auteur)
        │
        ├── ProcesVerbalRepository
        ├── LignePvRepository
        ├── ResultatModuleRepository
        ├── ArretRedoublantsRepository
        └── RedoublantEventPublisher (Kafka)
```

**Tables lues :** `proces_verbal`, `ligne_pv`, `resultat_module`

**Table créée :** `arret_redoublants`

---

## 6. Gestion des cas particuliers

| Cas | Comportement |
|-----|--------------|
| Aucun PV trouvé | `404 Not Found` |
| PV non DEFINITIF | `409 Conflict` |
| Arrêt déjà effectué | `409 Conflict` |
| `resultat_calcule` null (PV non délibéré) | `409 Conflict` (`PvNonDelibereException`) |
| Étudiant sans ligne pour un semestre | Semestre considéré non validé |
| Session 2 présente | Prioritaire sur session 1 |

---

## 7. Tests

| Classe de test | Nombre | Ce qui est testé |
|------------------|-----:|------------------|
| `RedoublantServiceTest` | 9 | Logique métier (Mockito) |
| `RedoublantControllerTest` | 7 | Endpoints, rôles, codes HTTP (`@WebMvcTest`) |
| `RepositoriesRedoublantTest` | 3 | Requêtes JPA (`@DataJpaTest` H2) |
| `RedoublantEventPublisherTest` | 1 | Publication Kafka (`@EmbeddedKafka`) |
| **Total** | **20** | |

**Couverture Jacoco (package `redoublant.service`) :**

- Instructions : 98 %
- Branches : 83 %

---

## 8. Configuration Kafka

Dans `application.yml` :

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JacksonJsonSerializer
```

⚠️ Utiliser `JacksonJsonSerializer` (Jackson 3) et non `JsonSerializer` (Jackson 2) pour supporter `Instant`.

---

## 9. Dépendances avec les autres microservices

| Microservice | Dépendance |
|---|---|
| `inscription-service` | Consomme `redoublants-arretes` pour mettre à jour le statut des étudiants |
| `notification-service` | Consomme `redoublants-arretes` pour notifier les étudiants |
| `document-service` | Consomme `redoublants-arretes` pour générer les exports PDF/Excel |
| `notes-service` (P3) | Fournit les résultats de délibération (`ligne_pv.resultat_calcule`, `resultat_module.decision`) |
| `notes-service` (F17) | Fournit les PV importés |

---

## 10. Démo Swagger

**Lancer le service :**

```powershell
.\mvnw.cmd spring-boot:run
```

**Ouvrir Swagger UI :** http://localhost:8083/swagger-ui/index.html

**Section `redoublant-controller` :**

```http
GET /api/notes/redoublants?annee=2025-2026&filiere=GINF
```

```http
POST /api/notes/redoublants/{annee}/arret?filiere=GINF
```

Tester avec un token Keycloak (`SCOLARITE` pour le POST, `SCOLARITE`/`DIRECTION`/`COORDONNATEUR` pour le GET).

---

## 8b. Vérifier Swagger (annotations `@Operation` / `@Tag`)

Ajoute ces annotations dans `RedoublantController` pour que Swagger soit lisible :

```java
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/notes/redoublants")
@Tag(name = "Redoublants", description = "Gestion des redoublants (F16)")
public class RedoublantController {

    @Operation(
        summary = "Consulter la liste des redoublants",
        description = "Retourne les étudiants redoublants et leurs modules à repasser pour une année et une filière. Read-only."
    )
    @GetMapping
    @PreAuthorize("hasAnyRole('SCOLARITE','DIRECTION','COORDONNATEUR')")
    public ResponseEntity<List<RedoublantDto>> consulter(
            @Parameter(description = "Année universitaire (ex. 2025-2026)", example = "2025-2026")
            @RequestParam String annee,
            @Parameter(description = "Code filière (ex. GINF)", example = "GINF")
            @RequestParam String filiere
    ) { ... }

    @Operation(
        summary = "Arrêter officiellement la liste des redoublants",
        description = "Vérifie que tous les PV sont DEFINITIF, persiste l'arrêt et publie l'événement Kafka redoublants-arretes. Retourne 409 si un PV n'est pas DEFINITIF ou si l'arrêt est déjà effectué."
    )
    @PostMapping("/{annee}/arret")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<ArretResultDto> arreter(
            @Parameter(description = "Année universitaire", example = "2025-2026")
            @PathVariable String annee,
            @Parameter(description = "Code filière", example = "GINF")
            @RequestParam String filiere,
            Authentication authentication
    ) { ... }
}
```

---

## 8c. Config Kafka en prod

Vérifie dans `application.yml` (ou `application-dev.yml`) :

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP:localhost:9092}
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.springframework.kafka.support.serializer.JacksonJsonSerializer
```

**Important :** `JacksonJsonSerializer` (Jackson 3) et non `JsonSerializer` (Jackson 2) pour supporter `Instant`. C'est ce qui a fait échouer le test Kafka.

---

## 8d. Vérification finale

```powershell
# 1. Compiler
.\mvnw.cmd compile

# 2. Lancer tes tests F16
.\mvnw.cmd test "-Dtest=RedoublantServiceTest,RedoublantControllerTest,RepositoriesRedoublantTest,RedoublantEventPublisherTest"

# 3. Lancer le service
.\mvnw.cmd spring-boot:run
```

Puis ouvre Swagger : http://localhost:8083/swagger-ui/index.html
