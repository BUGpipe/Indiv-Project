const $ = (id) => document.getElementById(id);

const baseUrl = () => {
  const v = $("baseUrl").value.trim();
  return v || "http://localhost:8080";
};

const commonHeaders = () => {
  const h = { "Content-Type": "application/json" };
  const key = $("apiKey").value.trim();
  if (key) h["X-Api-Key"] = key;
  return h;
};

const setBadge = (state, text) => {
  const el = $("healthBadge");
  el.textContent = text;
  el.className = "badge " + state;
};

const setMessage = (msg) => $("statusMessage").textContent = msg || "";

function randomId() {
  if (crypto.randomUUID) return crypto.randomUUID();
  return "xxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, function(c) {
    const r = (Math.random() * 16) | 0,
      v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

function setNow() {
  $("tsField").value = new Date().toISOString();
  updateCurl();
}

function prefillDemo() {
  $("srcField").value = "checkout-service";
  $("typeField").value = "ORDER_PLACED";
  $("tsField").value = new Date().toISOString();
  $("traceField").value = randomId();
  $("attrField").value = '{ "amount": 58.4, "currency": "USD", "channel": "APP" }';
  buildEvent();
}

function buildEvent() {
  try {
    const attributes = JSON.parse($("attrField").value || "{}");
    const payload = {
      source: $("srcField").value || "app",
      eventType: $("typeField").value || "EVENT",
      timestamp: $("tsField").value || new Date().toISOString(),
      traceId: $("traceField").value || randomId(),
      attributes,
    };
    $("eventPayload").value = JSON.stringify(payload, null, 2);
    updateCurl();
  } catch (e) {
    setMessage("Attributes JSON 无法解析：" + e.message);
  }
}

async function checkHealth() {
  setBadge("badge-warn", "Checking…");
  try {
    const res = await fetch(`${baseUrl()}/actuator/health`);
    const data = await res.json();
    setBadge("badge-ok", `UP • ${data.status || "OK"}`);
  } catch (e) {
    setBadge("badge-bad", "DOWN");
    setMessage(e.message);
  }
}

async function ingest() {
  const result = $("ingestResult");
  const btn = $("btnIngest");
  btn.disabled = true;
  try {
    const payload = JSON.parse($("eventPayload").value);
    const res = await fetch(`${baseUrl()}/api/v1/events`, {
      method: "POST",
      headers: commonHeaders(),
      body: JSON.stringify(payload),
    });
    result.textContent = `Status: ${res.status} ${res.statusText}`;
  } catch (e) {
    result.textContent = e.message;
  } finally {
    btn.disabled = false;
    updateCurl();
  }
}

async function fetchAggregates() {
  const result = $("aggResult");
  const params = new URLSearchParams({
    eventType: $("aggEventType").value,
    window: $("aggWindow").value,
    from: $("aggFrom").value,
    to: $("aggTo").value,
  });
  result.textContent = "Loading…";
  try {
    const res = await fetch(`${baseUrl()}/api/v1/aggregates?${params.toString()}`);
    const data = await res.json();
    result.textContent = JSON.stringify(data, null, 2);
    updateChart(data);
  } catch (e) {
    result.textContent = e.message;
  }
}

async function loadRules() {
  const list = $("rulesList");
  list.innerHTML = `<div class="hint">Loading…</div>`;
  try {
    const res = await fetch(`${baseUrl()}/api/v1/rules`);
    const data = await res.json();
    if (!Array.isArray(data) || !data.length) {
      list.innerHTML = `<div class="hint">No rules defined.</div>`;
      return;
    }
    list.innerHTML = "";
    data.forEach((rule) => {
      const div = document.createElement("div");
      div.className = "rule-item";
      div.innerHTML = `
        <div class="rule-meta">
          <strong>${rule.name}</strong>
          <div class="chip ${rule.enabled ? "" : "off"}">${rule.enabled ? "enabled" : "disabled"}</div>
        </div>
      `;
      const del = document.createElement("button");
      del.className = "ghost";
      del.textContent = "Delete";
      del.onclick = () => deleteRule(rule.id);
      div.appendChild(del);
      list.appendChild(div);
    });
  } catch (e) {
    list.innerHTML = `<div class="hint">${e.message}</div>`;
  }
}

async function createRule() {
  const result = $("ruleResult");
  try {
    const payload = JSON.parse($("rulePayload").value);
    const res = await fetch(`${baseUrl()}/api/v1/rules`, {
      method: "POST",
      headers: commonHeaders(),
      body: JSON.stringify(payload),
    });
    const data = await res.json();
    result.textContent = JSON.stringify(data, null, 2);
    loadRules();
  } catch (e) {
    result.textContent = e.message;
  }
}

async function deleteRule(id) {
  const result = $("ruleResult");
  try {
    const res = await fetch(`${baseUrl()}/api/v1/rules/${id}`, {
      method: "DELETE",
      headers: commonHeaders(),
    });
    result.textContent = `Delete: ${res.status}`;
    loadRules();
  } catch (e) {
    result.textContent = e.message;
  }
}

async function uploadRuleFile() {
  const input = $("ruleFile");
  const result = $("ruleResult");
  if (!input.files || !input.files.length) {
    result.textContent = "请选择 JSON 文件";
    return;
  }
  const file = input.files[0];
  const reader = new FileReader();
  reader.onload = async (e) => {
    try {
      const payload = JSON.parse(e.target.result);
      const res = await fetch(`${baseUrl()}/api/v1/rules`, {
        method: "POST",
        headers: commonHeaders(),
        body: JSON.stringify(payload),
      });
      const data = await res.json();
      result.textContent = JSON.stringify(data, null, 2);
      loadRules();
    } catch (err) {
      result.textContent = err.message;
    }
  };
  reader.readAsText(file);
}

function updateCurl() {
  const payload = $("eventPayload").value.trim();
  const key = $("apiKey").value.trim();
  const headerKey = key ? ` -H "X-Api-Key: ${key}"` : "";
  $("curlPreview").textContent =
    `curl -X POST "${baseUrl()}/api/v1/events"` +
    ` -H "Content-Type: application/json"${headerKey}` +
    ` -d '${payload}'`;
  document.querySelectorAll(".mini-grid .code").forEach((el) => {
    el.textContent = el.textContent.replace("{{base}}", baseUrl());
  });
}

function copyCurl() {
  const text = $("curlPreview").textContent;
  navigator.clipboard.writeText(text).then(() => {
    setMessage("Copied curl to clipboard");
    setTimeout(() => setMessage(""), 1500);
  });
}

// listeners
["baseUrl", "apiKey", "eventPayload"].forEach((id) =>
  $(id).addEventListener("input", () => {
    updateCurl();
    if (id === "baseUrl") checkHealth();
  })
);

// init
updateCurl();
checkHealth();
loadRules();
setNow();
prefillDemo();

// expose for buttons
window.ingest = ingest;
window.fetchAggregates = fetchAggregates;
window.loadRules = loadRules;
window.createRule = createRule;
window.copyCurl = copyCurl;
window.uploadRuleFile = uploadRuleFile;
window.prefillDemo = prefillDemo;
window.setNow = setNow;
window.buildEvent = buildEvent;

// chart
let chart;
function updateChart(data = []) {
  if (!Array.isArray(data)) return;
  const ctx = $("aggChart").getContext("2d");
  const labels = data.map((d) => d.windowStart);
  const counts = data.map((d) => d.count);
  const errors = data.map((d) => d.errorCount);
  if (chart) chart.destroy();
  chart = new Chart(ctx, {
    type: "line",
    data: {
      labels,
      datasets: [
        {
          label: "Count",
          data: counts,
          borderColor: "#22d3ee",
          backgroundColor: "rgba(34,211,238,0.15)",
          tension: 0.25,
          fill: true,
        },
        {
          label: "Error",
          data: errors,
          borderColor: "#f472b6",
          backgroundColor: "rgba(244,114,182,0.15)",
          tension: 0.25,
          fill: true,
        },
      ],
    },
    options: {
      plugins: {
        legend: {
          labels: { color: "#cbd5e1" },
        },
      },
      scales: {
        x: {
          ticks: { color: "#94a3b8" },
          grid: { color: "rgba(255,255,255,0.04)" },
        },
        y: {
          ticks: { color: "#94a3b8" },
          grid: { color: "rgba(255,255,255,0.06)" },
        },
      },
    },
  });
}
