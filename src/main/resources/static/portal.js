const reportForm = document.querySelector("#report-form");
const lookupForm = document.querySelector("#lookup-form");
const reportMessage = document.querySelector("#report-message");
const lookupMessage = document.querySelector("#lookup-message");
const issueIdInput = document.querySelector("#issue-id");
const statusLinkRow = document.querySelector("#status-link-row");
const statusLink = document.querySelector("#status-link");
let activeLookup;

function showMessage(element, message, error = false) {
    element.textContent = message;
    element.dataset.error = String(error);
}

function showStatusLink(issueId) {
    const url = new URL(window.location.href);
    url.searchParams.set("vorgang", issueId);
    window.history.replaceState(null, "", url);
    statusLink.href = url.href;
    statusLinkRow.hidden = false;
}

reportForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const unitReference = reportForm.elements.unitReference.value.trim();
    const description = reportForm.elements.description.value.trim();
    if (!unitReference || !description) {
        showMessage(reportMessage, "Bitte gib eine Wohnungsreferenz und eine Beschreibung ein.", true);
        return;
    }

    const button = reportForm.querySelector("button");
    button.disabled = true;
    showMessage(reportMessage, "Meldung wird gesendet …");
    try {
        const response = await fetch("api/issues", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ unitReference, description })
        });
        if (response.status !== 201) {
            showMessage(reportMessage, "Der Eingang konnte nicht bestätigt werden. HTTP " + response.status + ".", true);
            return;
        }

        const receipt = await response.json();
        reportForm.reset();
        issueIdInput.value = receipt.issueId;
        showMessage(reportMessage, "Meldung eingegangen. Vorgangsnummer " + receipt.issueId);
        showStatusLink(receipt.issueId);
        void lookupIssue(receipt.issueId);
    } catch {
        showMessage(reportMessage, "Der Eingang konnte nicht bestätigt werden. Prüfe, ob das Portal erreichbar ist.", true);
    } finally {
        button.disabled = false;
    }
});

async function lookupIssue(issueId) {
    activeLookup?.abort();
    const button = lookupForm.querySelector("button");
    if (!/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(issueId)) {
        activeLookup = undefined;
        button.disabled = false;
        statusLinkRow.hidden = true;
        showMessage(lookupMessage, "Bitte gib eine vollständige Vorgangsnummer ein.", true);
        return;
    }

    const lookup = new AbortController();
    activeLookup = lookup;
    statusLinkRow.hidden = statusLink.href !== window.location.href
        || new URL(statusLink.href).searchParams.get("vorgang") !== issueId;
    button.disabled = true;
    showMessage(lookupMessage, "Status wird abgefragt …");
    try {
        const response = await fetch("api/issues/" + encodeURIComponent(issueId), { signal: lookup.signal });
        if (lookup.signal.aborted) {
            return;
        }
        if (response.status === 404) {
            statusLinkRow.hidden = true;
            showMessage(lookupMessage, "Unbekannte Vorgangsnummer.", true);
            return;
        }
        if (!response.ok) {
            showMessage(lookupMessage, "Statusabfrage fehlgeschlagen. HTTP " + response.status + ".", true);
            return;
        }

        const result = await response.json();
        if (lookup.signal.aborted) {
            return;
        }
        const status = result.status === "DELIVERED"
            ? "Übergeben. Ticketnummer " + result.ticketReference
            : "Eingegangen. Die Übergabe steht noch aus.";
        showMessage(lookupMessage, status + " (Vorgang " + issueId + ")");
        showStatusLink(issueId);
    } catch {
        if (!lookup.signal.aborted) {
            showMessage(lookupMessage, "Die Statusabfrage konnte nicht abgeschlossen werden.", true);
        }
    } finally {
        if (activeLookup === lookup) {
            activeLookup = undefined;
            button.disabled = false;
        }
    }
}

lookupForm.addEventListener("submit", (event) => {
    event.preventDefault();
    void lookupIssue(issueIdInput.value.trim());
});

const linkedIssueId = new URL(window.location.href).searchParams.get("vorgang");
if (linkedIssueId) {
    issueIdInput.value = linkedIssueId;
    void lookupIssue(linkedIssueId);
}
