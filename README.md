# Mängelportal

Ein Portfolio-Projekt für die Wohnungswirtschaft. Mieter melden einen Mangel und erhalten eine Vorgangsnummer. Das Portal übergibt die Meldung anschließend an das Ticketsystem der Verwaltung.

## Erste Ausbaustufe

Das Portal bestätigt den Eingang erst nach dem Datenbank-Commit. Die Transaktion speichert die Meldung und einen Übergabeauftrag gemeinsam. Der Auftrag bleibt damit auch bei einem Ausfall des Ticketsystems erhalten.

| Status | Bedeutung |
| --- | --- |
| Eingegangen | Meldung und Übergabeauftrag sind dauerhaft gespeichert. |
| Übergeben | Das Ticketsystem hat eine Ticketnummer zurückgegeben. |

Die Integration verwendet die Auftrags-ID als Idempotenzschlüssel. Der Empfänger muss bei wiederholter Übergabe dieselbe Ticketnummer zurückgeben.

Die Demo arbeitet mit erfundenen Wohnungsreferenzen und Meldungen. Für einen öffentlichen Betrieb wären Anmeldung und eine Berechtigungsprüfung pro Wohnung erforderlich.

## Lokal starten

Voraussetzungen sind ein JDK ab 21, Maven und Docker Compose.

```sh
docker compose up -d --wait db
mvn verify
mvn spring-boot:run
```

Per HTTP lässt sich eine fiktive Meldung einreichen.

```http
POST http://localhost:8080/api/issues
Content-Type: application/json

{"unitReference":"DEMO-12","description":"Wasser unter der Spüle"}
```

Die API antwortet mit HTTP 201 sowie der Vorgangsnummer `issueId` und dem Status `RECEIVED`.
GitHub Actions führt die Integrationstests mit PostgreSQL aus.
