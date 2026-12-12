/**
 * Simulated Monitoring Agent (Demo / Development Telemetry Generator)
 *
 * Clearly marks all emitted metrics with `simulated: true` so operators
 * can distinguish demo telemetry from production monitoring probes.
 */

const API_BASE_URL = process.env.AGENT_API_BASE_URL || 'http://localhost:8080/api';
const AGENT_EMAIL = process.env.AGENT_EMAIL || 'admin@trustflow.io';
const AGENT_PASSWORD = process.env.AGENT_PASSWORD || 'Admin@12345';
const INTERVAL_MS = Number(process.env.AGENT_INTERVAL_MS || 10000);

let jwtToken = null;
let tick = 0;

async function authenticate() {
  const res = await fetch(`${API_BASE_URL}/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'X-Include-Token': 'true',
    },
    body: JSON.stringify({ email: AGENT_EMAIL, password: AGENT_PASSWORD }),
  });

  if (!res.ok) {
    const body = await res.text();
    throw new Error(`Agent authentication failed (${res.status}): ${body}`);
  }

  const data = await res.json();
  if (!data.token) {
    throw new Error('Backend did not return a JWT token for the agent.');
  }
  jwtToken = data.token;
  console.log(`[agent] Authenticated as ${data.user.email} (${data.user.role})`);
}

async function fetchServices() {
  const res = await fetch(`${API_BASE_URL}/services`, {
    headers: {
      Authorization: `Bearer ${jwtToken}`,
    },
  });

  if (res.status === 401) {
    await authenticate();
    return fetchServices();
  }
  if (!res.ok) {
    throw new Error(`Failed to fetch services (${res.status})`);
  }
  return res.json();
}

function generateRealisticTelemetry(service, cycle) {
  const name = service.name.toLowerCase();

  // Periodically simulate a realistic degradation wave for demo visibility
  const stressWave = cycle % 5 === 0 || cycle % 5 === 4;

  if (name.includes('payment') && stressWave) {
    return {
      responseTimeMs: 720 + Math.round(Math.random() * 260),
      dbConnectionUsagePct: Number((84 + Math.random() * 12).toFixed(1)),
      timeoutRatePct: Number((5.8 + Math.random() * 3.5).toFixed(2)),
      failureRatePct: Number((5.2 + Math.random() * 3.0).toFixed(2)),
      requestCount: 380 + Math.floor(Math.random() * 140),
      simulated: true,
    };
  }

  if (name.includes('order') && cycle % 4 === 0) {
    return {
      responseTimeMs: 560 + Math.round(Math.random() * 140),
      dbConnectionUsagePct: Number((81 + Math.random() * 8).toFixed(1)),
      timeoutRatePct: Number((2.2 + Math.random() * 2.0).toFixed(2)),
      failureRatePct: Number((1.8 + Math.random() * 1.8).toFixed(2)),
      requestCount: 290 + Math.floor(Math.random() * 90),
      simulated: true,
    };
  }

  return {
    responseTimeMs: 110 + Math.round(Math.random() * 140),
    dbConnectionUsagePct: Number((32 + Math.random() * 28).toFixed(1)),
    timeoutRatePct: Number((0.1 + Math.random() * 0.9).toFixed(2)),
    failureRatePct: Number((0.1 + Math.random() * 0.8).toFixed(2)),
    requestCount: 200 + Math.floor(Math.random() * 300),
    simulated: true,
  };
}

async function emitMetricsCycle() {
  tick += 1;
  try {
    const services = await fetchServices();
    if (!services.length) {
      console.log('[agent] No registered services found. Waiting...');
      return;
    }

    for (const svc of services) {
      const payload = generateRealisticTelemetry(svc, tick);
      const res = await fetch(`${API_BASE_URL}/metrics/${svc.id}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${jwtToken}`,
        },
        body: JSON.stringify(payload),
      });

      if (!res.ok) {
        const text = await res.text();
        console.error(`[agent] Failed posting metric for ${svc.name}: ${res.status} ${text}`);
        continue;
      }

      const result = await res.json();
      const incInfo = result.generatedIncidentId ? ` | Incident #${result.generatedIncidentId}` : '';
      console.log(
        `[agent][DEMO] ${svc.name} -> ${result.healthStatus} (risk=${result.calculatedRiskScore}, latency=${result.responseTimeMs}ms, db=${result.dbConnectionUsagePct}%${incInfo})`
      );
    }
  } catch (err) {
    console.error('[agent] Cycle error:', err.message);
  }
}

async function main() {
  console.log(`[agent] Starting Simulated Monitoring Agent -> ${API_BASE_URL} (interval=${INTERVAL_MS}ms)`);
  await authenticate();
  await emitMetricsCycle();
  setInterval(emitMetricsCycle, INTERVAL_MS);
}

main().catch((err) => {
  console.error('[agent] Fatal startup error:', err.message);
  process.exit(1);
});
