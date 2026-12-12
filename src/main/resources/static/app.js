const els = {
    statusBadge: document.getElementById("status-badge"),
    fromStop: document.getElementById("from-stop"),
    toStop: document.getElementById("to-stop"),
    swapBtn: document.getElementById("swap-stops"),
    planForm: document.getElementById("plan-form"),
    planResult: document.getElementById("plan-result"),
    alertForm: document.getElementById("alert-form"),
    alertRoute: document.getElementById("alert-route"),
    alertStatus: document.getElementById("alert-status"),
    delayField: document.getElementById("delay-field"),
    alertDelay: document.getElementById("alert-delay"),
    alertReason: document.getElementById("alert-reason"),
    alertsFeedback: document.getElementById("alerts-feedback"),
    alertsList: document.getElementById("alerts-list"),
    networkCounts: document.getElementById("network-counts"),
    routesList: document.getElementById("routes-list"),
    stopForm: document.getElementById("stop-form"),
    stopId: document.getElementById("stop-id"),
    stopName: document.getElementById("stop-name"),
    stopZone: document.getElementById("stop-zone"),
    stopType: document.getElementById("stop-type"),
    stopFeedback: document.getElementById("stop-feedback")
};

let stopsById = new Map();

async function fetchJson(url, options = {}) {
    const response = await fetch(url, options);
    const text = await response.text();
    const data = text ? JSON.parse(text) : null;
    if (!response.ok) {
        const message = (data && (data.detail || data.message || data.error)) || `Request failed (${response.status})`;
        throw new Error(message);
    }
    return data;
}

function createEl(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined) node.textContent = text;
    return node;
}

function showFeedback(el, message, isError = false) {
    el.hidden = false;
    el.textContent = message;
    el.classList.toggle("error", isError);
}

async function loadStatus() {
    try {
        const data = await fetchJson("/api/status");
        els.statusBadge.textContent = `${data.service} • ${data.status} • v${data.version}`;
        els.statusBadge.className = "badge badge-up";
    } catch {
        els.statusBadge.textContent = "Offline";
        els.statusBadge.className = "badge badge-suspended";
    }
}

async function loadNetwork() {
    const prevFrom = els.fromStop.value || "S4";
    const prevTo = els.toStop.value || "S6";

    const [stops, routes] = await Promise.all([
        fetchJson("/api/stops"),
        fetchJson("/api/routes")
    ]);

    stopsById = new Map(stops.map(s => [s.id, s]));
    els.networkCounts.textContent = `${stops.length} stops • ${routes.length} routes`;

    populateStopSelect(els.fromStop, stops, prevFrom);
    populateStopSelect(els.toStop, stops, prevTo);
    populateRouteSelect(els.alertRoute, routes);
    renderRoutes(routes);
}

function populateStopSelect(selectEl, stops, preferredId) {
    selectEl.replaceChildren();
    for (const stop of stops) {
        const opt = new Option(`${stop.id} — ${stop.name} (${stop.type})`, stop.id);
        selectEl.add(opt);
    }
    if (stopsById.has(preferredId)) {
        selectEl.value = preferredId;
    }
}

function populateRouteSelect(selectEl, routes) {
    const prev = selectEl.value;
    selectEl.replaceChildren();
    for (const route of routes) {
        selectEl.add(new Option(`${route.id} (${route.code}) — ${route.name}`, route.id));
    }
    if (prev) selectEl.value = prev;
}

function renderRoutes(routes) {
    els.routesList.replaceChildren();
    for (const route of routes) {
        const item = createEl("li", "list-item");
        const left = createEl("div");
        left.append(
            createEl("strong", null, `${route.code} · ${route.name}`),
            createEl("div", "muted", `${route.id} · ${route.mode} · ${route.stopIds.join(" → ")}`)
        );
        const right = createEl("span", "badge badge-muted", `${route.minutesPerStop}m/stop`);
        item.append(left, right);
        els.routesList.append(item);
    }
}

async function planTrip() {
    const from = els.fromStop.value;
    const to = els.toStop.value;
    if (!from || !to) return;

    try {
        const plan = await fetchJson(`/api/plan?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`);
        renderPlan(plan);
    } catch (err) {
        els.planResult.replaceChildren(createEl("p", "feedback error", err.message));
    }
}

function renderPlan(plan) {
    els.planResult.replaceChildren();

    const summary = createEl("div", "summary-bar");
    summary.append(
        createEl("strong", null, `${plan.fromStopName} → ${plan.toStopName}`),
        createEl("span", "badge badge-up", `${plan.estimatedMinutes} min`),
        createEl("span", "badge badge-muted", `${plan.transfers} transfer(s)`),
        createEl("span", "badge badge-muted", `${plan.totalHops} hop(s)`)
    );
    els.planResult.append(summary);

    if (plan.legs.length === 0) {
        els.planResult.append(createEl("p", "muted", "You are already at your destination stop."));
        return;
    }

    for (const leg of plan.legs) {
        const card = createEl("div", `leg-card${leg.delayMinutes > 0 ? " delayed" : ""}`);
        const title = createEl("strong", null, `${leg.routeCode} (${leg.mode}) — ${leg.routeName}`);
        const pathNames = leg.stopIds.map(id => {
            const stop = stopsById.get(id);
            return stop ? `${stop.name} (${id})` : id;
        }).join(" → ");
        const details = createEl(
            "div",
            "muted",
            `${leg.estimatedMinutes} min${leg.delayMinutes > 0 ? ` (includes +${leg.delayMinutes}m delay)` : ""} · ${pathNames}`
        );
        card.append(title, details);
        els.planResult.append(card);
    }
}

async function loadAlerts() {
    const alerts = await fetchJson("/api/alerts");
    els.alertsList.replaceChildren();

    if (alerts.length === 0) {
        els.alertsList.append(createEl("li", "list-item muted", "All routes operating normally."));
        return;
    }

    for (const alert of alerts) {
        const item = createEl("li", "list-item");
        const info = createEl("div");
        const badgeClass = alert.status === "SUSPENDED" ? "badge badge-suspended" : "badge badge-delay";
        const label = alert.status === "DELAYED" ? `${alert.status} +${alert.delayMinutes}m` : alert.status;

        info.append(
            createEl("strong", null, `${alert.routeId} `),
            createEl("span", badgeClass, label),
            createEl("div", "muted", alert.reason)
        );

        const clearBtn = createEl("button", "btn-danger-sm", "Clear");
        clearBtn.type = "button";
        clearBtn.addEventListener("click", async () => {
            await fetchJson(`/api/alerts/${encodeURIComponent(alert.routeId)}`, { method: "DELETE" });
            showFeedback(els.alertsFeedback, `Cleared alert for ${alert.routeId}.`);
            await loadAlerts();
            await planTrip();
        });

        item.append(info, clearBtn);
        els.alertsList.append(item);
    }
}

els.planForm.addEventListener("submit", (e) => {
    e.preventDefault();
    planTrip();
});

els.swapBtn.addEventListener("click", () => {
    const temp = els.fromStop.value;
    els.fromStop.value = els.toStop.value;
    els.toStop.value = temp;
    planTrip();
});

els.alertStatus.addEventListener("change", () => {
    const suspended = els.alertStatus.value === "SUSPENDED";
    els.delayField.hidden = suspended;
    els.alertDelay.required = !suspended;
});

els.alertForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const status = els.alertStatus.value;
        const payload = {
            routeId: els.alertRoute.value,
            status,
            delayMinutes: status === "SUSPENDED" ? 0 : Number(els.alertDelay.value),
            reason: els.alertReason.value
        };
        await fetchJson("/api/alerts", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        showFeedback(els.alertsFeedback, `Alert saved for ${payload.routeId}.`);
        await loadAlerts();
        await planTrip();
    } catch (err) {
        showFeedback(els.alertsFeedback, err.message, true);
    }
});

els.stopForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const payload = {
            id: els.stopId.value,
            name: els.stopName.value,
            zone: els.stopZone.value,
            type: els.stopType.value
        };
        const created = await fetchJson("/api/stops", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        showFeedback(els.stopFeedback, `Added stop ${created.id} (${created.name}).`);
        els.stopForm.reset();
        await loadNetwork();
    } catch (err) {
        showFeedback(els.stopFeedback, err.message, true);
    }
});

document.addEventListener("DOMContentLoaded", async () => {
    await Promise.all([loadStatus(), loadNetwork(), loadAlerts()]);
    await planTrip();
});
