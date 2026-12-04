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

Für die vollständige Demo genügt Docker Desktop. Führe im Projektordner aus:

```sh
docker compose --profile demo up -d --build
```

Warte auf `Started IssuePortalApplication` in `docker compose logs -f portal`
und öffne http://localhost:8080/. Die Demo-Übergabe ist dabei aktiv. Falls
noch eine lokal gestartete Anwendung Port 8080 belegt, beende sie zuerst.
Mit `docker compose --profile demo stop` stoppst du die Demo. Die Meldungen
bleiben im PostgreSQL-Volume gespeichert.

### Entwicklung mit lokalem Maven

Für diesen Start brauchst du zusätzlich Maven und ein JDK ab 21.

```sh
docker compose up -d --wait db
mvn verify
mvn spring-boot:run
```

Im Browser öffnest du das Mängelportal unter http://localhost:8080/. Dort
kannst du eine Meldung absenden und ihren Status per Vorgangsnummer prüfen.
Nach dem Absenden zeigt das Portal den aktuellen Status und einen Direktlink.
Beim erneuten Öffnen des Links fragt es den Status des Vorgangs automatisch ab.

Per HTTP lässt sich eine fiktive Meldung einreichen.

```http
POST http://localhost:8080/api/issues
Content-Type: application/json

{"unitReference":"DEMO-12","description":"Wasser unter der Spüle"}
```

Die API antwortet mit HTTP 201 sowie der Vorgangsnummer `issueId` und dem Status `RECEIVED`.
Der `Location`-Header verweist auf `GET /api/issues/{issueId}`. Die Statusabfrage
liefert `RECEIVED`, solange der Auftrag offen ist, oder `DELIVERED` mit der
`ticketReference` nach der Übergabe. Für eine unbekannte Vorgangsnummer liefert
sie HTTP 404. Die Statusabfrage ist Teil der lokalen Demo.
GitHub Actions führt die Integrationstests mit PostgreSQL aus.

## Übergabe lokal ausprobieren

Starte das Backend mit aktivierter Demo-Übergabe. In PowerShell geht das so:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--issue-portal.handoff.demo-enabled=true"
```

Der Demo-Adapter verarbeitet auch bereits gespeicherte Aufträge und erzeugt aus der
Auftrags-ID eine wiederholbare Ticketnummer. Das Portal speichert die Nummer und
den Übergabezeitpunkt in PostgreSQL. Die HTTP-Antwort beim Eingang bleibt `RECEIVED`.

```sql
SELECT issue_id, ticket_reference, delivered_at
FROM handoff_job
ORDER BY created_at DESC;
```

Der Worker verarbeitet jeweils einen fälligen Auftrag. Meldet der Adapter eine
vorübergehende Nichtverfügbarkeit, bleibt der Auftrag offen und wird frühestens
nach 30 Sekunden erneut versucht.
