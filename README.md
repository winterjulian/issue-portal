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
