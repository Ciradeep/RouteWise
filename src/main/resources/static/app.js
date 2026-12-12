const els = {
    statusBadge: document.getElementById("status-badge"),
    fromStop: document.getElementById("from-stop"),
    toStop: document.getElementById("to-stop"),
    planTime: document.getElementById("plan-time"),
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
    timetableRoute: document.getElementById("timetable-route"),
    timetableStatus: document.getElementById("timetable-status"),
    timetableNote: document.getElementById("timetable-note"),
    timetableGrid: document.getElementById("timetable-grid"),
    departureForm: document.getElementById("departure-form"),
    depDirection: document.getElementById("dep-direction"),
    depTime: document.getElementById("dep-time"),
    depFeedback: document.getElementById("dep-feedback"),
    networkCounts: document.getElementById("network-counts"),
    routesList: document.getElementById("routes-list"),
    stopForm: document.getElementById("stop-form"),
    stopId: document.getElementById("stop-id"),
    stopName: document.getElementById("stop-name"),
    stopZone: document.getElementById("stop-zone"),
    stopType: document.getElementById("stop-type"),
    stopFeedback: document.getElementById("stop-feedback"),
    routeForm: document.getElementById("route-form"),
    routeId: document.getElementById("route-id"),
    routeCode: document.getElementById("route-code"),
    routeName: document.getElementById("route-name"),
    routeStops: document.getElementById("route-stops"),
    routeFreq: document.getElementById("route-freq"),
    routeMinStop: document.getElementById("route-min-stop"),
    routeFeedback: document.getElementById("route-feedback")
};

let stopsById = new Map();
let routesById = new Map();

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

function defaultTimeHHMM() {
    const now = new Date();
    const hh = String(now.getHours()).padStart(2, "0");
    const mm = String(now.getMinutes()).padStart(2, "0");
    return `${hh}:${mm}`;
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
    const prevFrom = els.fromStop.value || "CBE_UKK";
    const prevTo = els.toStop.value || "CBE_APT";

    const [stops, routes] = await Promise.all([
        fetchJson("/api/stops"),
        fetchJson("/api/routes")
    ]);

    stopsById = new Map(stops.map(s => [s.id, s]));
    routesById = new Map(routes.map(r => [r.id, r]));
    els.networkCounts.textContent = `${stops.length} stops • ${routes.length} routes`;

    populateStopSelect(els.fromStop, stops, prevFrom);
    populateStopSelect(els.toStop, stops, prevTo);
    populateRouteSelect(els.alertRoute, routes);
    populateRouteSelect(els.timetableRoute, routes);
    renderRoutes(routes);
}

function populateStopSelect(selectEl, stops, preferredId) {
    selectEl.replaceChildren();
    for (const stop of stops) {
        const tag = stop.verified ? "" : (stop.dataSource === "USER_ADDED" ? " [Added]" : " [Directory]");
        selectEl.add(new Option(`${stop.name} (${stop.zone})${tag}`, stop.id));
    }
    if (stopsById.has(preferredId)) {
        selectEl.value = preferredId;
    }
}

function populateRouteSelect(selectEl, routes) {
    const prev = selectEl.value;
    selectEl.replaceChildren();
    for (const route of routes) {
        selectEl.add(new Option(`Bus ${route.code} — ${route.name} (${route.id})`, route.id));
    }
    if (prev && routesById.has(prev)) {
        selectEl.value = prev;
    }
}

function renderRoutes(routes) {
    els.routesList.replaceChildren();
    for (const route of routes) {
        const item = createEl("li", "list-item");
        const left = createEl("div");
        const stopNames = route.stopIds.map(id => stopsById.get(id)?.name || id).join(" → ");

        const titleRow = createEl("div");
        titleRow.append(
            createEl("span", "badge badge-bus", `Bus ${route.code}`),
            createEl("strong", null, ` ${route.name}`)
        );

        const metaBadge = route.routeVerified
            ? createEl("span", "badge badge-up", "CCMC Verified Corridor")
            : createEl("span", "badge badge-delay", route.dataSource === "USER_ADDED" ? "User Added" : "Directory Corridor (Unverified)");
        const schedBadge = route.scheduleVerified
            ? createEl("span", "badge badge-up", "Verified Schedule")
            : createEl("span", "badge badge-delay", "Est. Schedule & Times");

        const badgesRow = createEl("div", "summary-bar");
        badgesRow.style.margin = "0.4rem 0 0.25rem";
        badgesRow.append(metaBadge, schedBadge, createEl("span", "badge badge-muted", `~${route.minutesPerStop}m/stop (est.)`));

        left.append(
            titleRow,
            badgesRow,
            createEl("div", "muted", stopNames),
            createEl("div", "muted", `Source: ${route.dataSource}`)
        );
        item.append(left);
        els.routesList.append(item);
    }
}

async function loadTimetable() {
    const routeId = els.timetableRoute.value;
    if (!routeId) return;
    const route = routesById.get(routeId);
    const departures = await fetchJson(`/api/routes/${encodeURIComponent(routeId)}/departures`);

    els.timetableStatus.textContent = route?.scheduleVerified ? "Verified Timetable" : "Estimated Timetable";
    els.timetableNote.textContent = route?.scheduleNote || "No schedule metadata available.";

    const outbound = departures.filter(d => d.direction === "OUTBOUND");
    const ret = departures.filter(d => d.direction === "RETURN");
    const firstStop = route ? (stopsById.get(route.stopIds[0])?.name || route.stopIds[0]) : "Start";
    const lastStop = route ? (stopsById.get(route.stopIds[route.stopIds.length - 1])?.name || route.stopIds[route.stopIds.length - 1]) : "End";

    els.timetableGrid.replaceChildren(
        buildTimetableColumn(`Outbound (from ${firstStop})`, outbound),
        buildTimetableColumn(`Return (from ${lastStop})`, ret)
    );
}

function buildTimetableColumn(title, items) {
    const col = createEl("div", "tt-col");
    col.append(createEl("h4", null, title));
    const chips = createEl("div", "tt-times");
    if (items.length === 0) {
        chips.append(createEl("span", "muted", "No departures recorded."));
    } else {
        for (const item of items) {
            chips.append(createEl("span", "time-chip", item.departureTime));
        }
    }
    col.append(chips);
    return col;
}

async function planTrip() {
    const from = els.fromStop.value;
    const to = els.toStop.value;
    const time = els.planTime.value;
    if (!from || !to) return;

    try {
        const query = `from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}${time ? `&time=${encodeURIComponent(time)}` : ""}`;
        const plan = await fetchJson(`/api/plan?${query}`);
        renderPlan(plan);
    } catch (err) {
        els.planResult.replaceChildren(createEl("p", "feedback error", err.message));
    }
}

function renderPlan(plan) {
    els.planResult.replaceChildren();

    const hasEstimatedLeg = plan.legs.some(leg => !leg.scheduleVerified);
    const summary = createEl("div", "summary-bar");
    summary.append(
        createEl("strong", null, `${plan.fromStopName} → ${plan.toStopName}`),
        createEl("span", "badge badge-up", `${plan.departureTime} → ${plan.arrivalTime}`),
        createEl("span", "badge badge-bus", `${plan.estimatedMinutes} min total`),
        createEl("span", "badge badge-muted", `${plan.waitingMinutes}m wait · ${plan.rideMinutes}m ride`),
        createEl("span", "badge badge-muted", `${plan.transfers} transfer(s)`)
    );
    if (hasEstimatedLeg) {
        summary.append(createEl("span", "badge badge-delay", "Est. Schedule & Times"));
    }
    els.planResult.append(summary);

    if (plan.activeAlerts && plan.activeAlerts.length > 0) {
        const banner = createEl("div", "alert-banner");
        const alertText = plan.activeAlerts
            .map(a => `${routesById.get(a.routeId)?.code || a.routeId} (${a.status}${a.delayMinutes > 0 ? ` +${a.delayMinutes}m` : ""}): ${a.reason}`)
            .join(" | ");
        banner.textContent = `Active Service Alerts: ${alertText}`;
        els.planResult.append(banner);
    }

    if (plan.legs.length === 0) {
        els.planResult.append(createEl("p", "muted", plan.scheduleNotice));
        return;
    }

    for (const leg of plan.legs) {
        const card = createEl("div", `leg-card${leg.delayMinutes > 0 ? " delayed" : ""}`);
        const header = createEl("div", "leg-header");
        const left = createEl("div");
        left.append(
            createEl("span", "badge badge-bus", `Bus ${leg.routeCode}`),
            createEl("strong", null, ` ${leg.routeName} (${leg.direction}) `),
            createEl("span", leg.routeVerified ? "badge badge-up" : "badge badge-delay", leg.routeVerified ? "CCMC Corridor" : "Directory Corridor"),
            createEl("span", leg.scheduleVerified ? "badge badge-up" : "badge badge-delay", leg.scheduleVerified ? "Verified Schedule" : "Est. Schedule")
        );
        const timing = createEl(
            "span",
            "badge badge-muted",
            `${leg.departureTime} → ${leg.arrivalTime} (${leg.waitingMinutes}m wait + ${leg.rideMinutes}m ride)`
        );
        header.append(left, timing);

        const pathText = leg.stopNames.join(" → ");
        const alertNote = leg.alertStatus
            ? ` • Alert: ${leg.alertStatus}${leg.delayMinutes > 0 ? ` (+${leg.delayMinutes}m)` : ""} (${leg.alertReason})`
            : "";
        const details = createEl("div", "muted", `${pathText}${alertNote}`);

        card.append(header, details);
        els.planResult.append(card);
    }

    if (plan.alternatives && plan.alternatives.length > 0) {
        const altSection = createEl("div", "alternatives-section");
        altSection.append(createEl("h3", null, "Alternative Journeys"));
        for (const alt of plan.alternatives) {
            const altCard = createEl("div", "alt-card");
            const buses = alt.legs.map(l => `Bus ${l.routeCode} (${l.fromStopName} → ${l.toStopName})`).join(" → ");
            const top = createEl("div", "summary-bar");
            top.style.marginBottom = "0.25rem";
            const altHasEstimated = alt.legs.some(l => !l.scheduleVerified);
            top.append(
                createEl("span", "badge badge-muted", `${alt.departureTime} → ${alt.arrivalTime}`),
                createEl("span", "badge badge-bus", `${alt.estimatedMinutes} min`),
                createEl("span", "badge badge-muted", `${alt.transfers} transfer(s)`),
                createEl("span", "badge badge-muted", `${alt.waitingMinutes}m wait`),
                createEl("span", altHasEstimated ? "badge badge-delay" : "badge badge-up", altHasEstimated ? "Est. Schedule" : "Verified Schedule")
            );
            altCard.append(top, createEl("div", "muted", buses));
            altSection.append(altCard);
        }
        els.planResult.append(altSection);
    }

    if (plan.scheduleNotice) {
        els.planResult.append(createEl("div", "notice-box muted", plan.scheduleNotice));
    }
}

async function loadAlerts() {
    const alerts = await fetchJson("/api/alerts");
    els.alertsList.replaceChildren();

    if (alerts.length === 0) {
        els.alertsList.append(createEl("li", "list-item muted", "All Coimbatore bus routes operating normally."));
        return;
    }

    for (const alert of alerts) {
        const item = createEl("li", "list-item");
        const info = createEl("div");
        const isBlocking = alert.status === "SUSPENDED" || alert.status === "CANCELLED";
        const badgeClass = isBlocking ? "badge badge-suspended" : "badge badge-delay";
        const label = alert.delayMinutes > 0 ? `${alert.status} +${alert.delayMinutes}m` : alert.status;
        const code = routesById.get(alert.routeId)?.code || alert.routeId;

        info.append(
            createEl("strong", null, `Bus ${code} (${alert.routeId}) `),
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

els.timetableRoute.addEventListener("change", () => {
    loadTimetable();
});

els.alertStatus.addEventListener("change", () => {
    const blocking = els.alertStatus.value === "SUSPENDED" || els.alertStatus.value === "CANCELLED";
    els.delayField.hidden = blocking;
    els.alertDelay.required = !blocking;
});

els.alertForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const status = els.alertStatus.value;
        const blocking = status === "SUSPENDED" || status === "CANCELLED";
        const payload = {
            routeId: els.alertRoute.value,
            status,
            delayMinutes: blocking ? 0 : Number(els.alertDelay.value),
            reason: els.alertReason.value
        };
        await fetchJson("/api/alerts", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        showFeedback(els.alertsFeedback, `Alert reported for ${payload.routeId}.`);
        await loadAlerts();
        await planTrip();
    } catch (err) {
        showFeedback(els.alertsFeedback, err.message, true);
    }
});

els.departureForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    const routeId = els.timetableRoute.value;
    try {
        await fetchJson(`/api/routes/${encodeURIComponent(routeId)}/departures`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                direction: els.depDirection.value,
                departureTime: els.depTime.value,
                verified: true
            })
        });
        showFeedback(els.depFeedback, `Added verified departure ${els.depTime.value} (${els.depDirection.value}).`);
        await loadTimetable();
        await planTrip();
    } catch (err) {
        showFeedback(els.depFeedback, err.message, true);
    }
});

els.stopForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const created = await fetchJson("/api/stops", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                id: els.stopId.value,
                name: els.stopName.value,
                zone: els.stopZone.value,
                type: els.stopType.value
            })
        });
        showFeedback(els.stopFeedback, `Added stop ${created.id} (${created.name}).`);
        els.stopForm.reset();
        await loadNetwork();
    } catch (err) {
        showFeedback(els.stopFeedback, err.message, true);
    }
});

els.routeForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        const stopIds = els.routeStops.value.split(",").map(s => s.trim()).filter(Boolean);
        const created = await fetchJson("/api/routes", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                id: els.routeId.value,
                code: els.routeCode.value,
                name: els.routeName.value,
                mode: "BUS",
                stopIds,
                frequencyMinutes: Number(els.routeFreq.value),
                minutesPerStop: Number(els.routeMinStop.value)
            })
        });
        showFeedback(els.routeFeedback, `Added Bus ${created.code} (${created.name}).`);
        els.routeForm.reset();
        await loadNetwork();
        await loadTimetable();
    } catch (err) {
        showFeedback(els.routeFeedback, err.message, true);
    }
});

document.addEventListener("DOMContentLoaded", async () => {
    els.planTime.value = defaultTimeHHMM();
    await Promise.all([loadStatus(), loadNetwork()]);
    await Promise.all([loadAlerts(), loadTimetable()]);
    await planTrip();
});
