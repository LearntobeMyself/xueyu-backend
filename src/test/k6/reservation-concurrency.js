import http from "k6/http";
import { check, sleep } from "k6";
import { Counter, Trend } from "k6/metrics";

const businessSuccess = new Counter("reservation_business_success");
const businessConflict = new Counter("reservation_business_conflict");
const expectedFailure = new Counter("reservation_expected_failure");
const unexpectedResult = new Counter("reservation_unexpected_result");
const reservationDuration = new Trend("reservation_duration", true);

const baseUrl = __ENV.BASE_URL || "http://host.docker.internal:18080/api";
const mode = __ENV.MODE || "overlap";
const vus = Number(__ENV.VUS || "200");
const reserveDate = __ENV.RESERVE_DATE;
const summaryPath = __ENV.SUMMARY_PATH || "/evidence/summary.json";

export const options = {
  scenarios: {
    reservation: {
      executor: "per-vu-iterations",
      vus,
      iterations: 1,
      maxDuration: "90s",
    },
  },
  thresholds: {
    reservation_unexpected_result: ["count==0"],
    http_req_failed: ["rate==0"],
  },
  summaryTrendStats: ["avg", "min", "med", "max", "p(90)", "p(95)", "p(99)"],
};

export function setup() {
  const response = http.post(
    `${baseUrl}/auth/login`,
    JSON.stringify({
      personId: __ENV.PERSON_ID || "2024091204005",
      password: __ENV.PASSWORD || "12345678",
    }),
    { headers: { "Content-Type": "application/json" } },
  );
  const parsed = parseBody(response);
  check(response, {
    "login HTTP status is 200": (r) => r.status === 200,
    "login business code is 200": () => parsed.code === 200,
    "login returns access token": () => Boolean(parsed.data && parsed.data.accessToken),
  });
  if (!parsed.data || !parsed.data.accessToken) {
    throw new Error(`Login failed: HTTP ${response.status}, body=${response.body}`);
  }
  return {
    accessToken: parsed.data.accessToken,
    synchronizedStartAt: Date.now() + 10000,
  };
}

export default function (data) {
  sleep((__VU % 20) * 0.05);
  const prewarm = http.get(`${baseUrl}/actuator/health`, {
    tags: { request_type: "connection_prewarm" },
  });
  if (prewarm.status !== 200) {
    unexpectedResult.add(1);
    return;
  }
  const waitSeconds = (data.synchronizedStartAt - Date.now()) / 1000;
  if (waitSeconds > 0) {
    sleep(waitSeconds);
  }

  const request = reservationFor(mode, __VU);
  const response = http.post(
    `${baseUrl}/reserve/create`,
    JSON.stringify(request),
    {
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${data.accessToken}`,
      },
      tags: { scenario_mode: mode },
    },
  );
  reservationDuration.add(response.timings.duration, { scenario_mode: mode });
  const parsed = parseBody(response);

  if (response.status !== 200) {
    unexpectedResult.add(1);
    return;
  }
  if (parsed.code === 200) {
    businessSuccess.add(1);
  } else if (parsed.code === 409) {
    businessConflict.add(1);
  } else if (mode === "invalid" && parsed.code === 404) {
    expectedFailure.add(1);
  } else {
    unexpectedResult.add(1);
  }
}

export function teardown() {
  // Keep the k6 dashboard exporter alive long enough to flush short burst
  // scenarios (for example, invalid-seat requests finishing within 100 ms).
  sleep(Number(__ENV.DASHBOARD_SETTLE_SECONDS || "1.2"));
}

export function handleSummary(data) {
  const sanitized = JSON.parse(JSON.stringify(data));
  delete sanitized.setup_data;
  return {
    stdout: textSummary(data),
    [summaryPath]: JSON.stringify(sanitized, null, 2),
  };
}

function reservationFor(currentMode, vu) {
  if (currentMode === "different") {
    return payload(92000 + vu, "13:00", "14:00");
  }
  if (currentMode === "nonoverlap") {
    const startHour = 8 + vu - 1;
    return payload(91002, hour(startHour), hour(startHour + 1));
  }
  if (currentMode === "invalid") {
    return payload(999999, "13:00", "14:00");
  }
  return payload(91001, "13:00", "14:00");
}

function payload(seatId, startTime, endTime) {
  return {
    seatId,
    reserveDate,
    startTime,
    endTime,
    userList: [__ENV.PERSON_ID || "2024091204005"],
  };
}

function hour(value) {
  return `${String(value).padStart(2, "0")}:00`;
}

function parseBody(response) {
  try {
    return response.json();
  } catch (error) {
    return { code: null, message: `non-JSON response: ${error}` };
  }
}

function textSummary(data) {
  const metric = (name, field = "count") =>
    data.metrics[name] && data.metrics[name].values[field] !== undefined
      ? data.metrics[name].values[field]
      : 0;
  return [
    `mode=${mode}`,
    `vus=${vus}`,
    `businessSuccess=${metric("reservation_business_success")}`,
    `businessConflict=${metric("reservation_business_conflict")}`,
    `expectedFailure=${metric("reservation_expected_failure")}`,
    `unexpected=${metric("reservation_unexpected_result")}`,
    `durationAvgMs=${metric("reservation_duration", "avg")}`,
    `durationP95Ms=${metric("reservation_duration", "p(95)")}`,
    `durationP99Ms=${metric("reservation_duration", "p(99)")}`,
    "",
  ].join("\n");
}
