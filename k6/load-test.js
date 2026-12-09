import http from 'k6/http';
import { check, sleep } from 'k6';

// Measure, don't invent. Run against a gateway created from the Petstore spec:
//   BASE_URL=http://localhost:8080 GATEWAY_ID=<id> k6 run k6/load-test.js
export const options = {
  scenarios: {
    tool_list: {
      executor: 'constant-vus',
      vus: 10,
      duration: '30s',
      exec: 'listTools',
    },
    tool_call: {
      executor: 'constant-vus',
      vus: 10,
      duration: '30s',
      exec: 'callTool',
      startTime: '30s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const GATEWAY_ID = __ENV.GATEWAY_ID || 'replace-me';
const AGENT_TOKEN = __ENV.AGENT_TOKEN || 'replace-me';

function rpc(body) {
  return http.post(`${BASE_URL}/mcp/${GATEWAY_ID}`, JSON.stringify(body), {
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json, text/event-stream',
      Authorization: `Bearer ${AGENT_TOKEN}`,
    },
  });
}

export function listTools() {
  const response = rpc({ jsonrpc: '2.0', id: 1, method: 'tools/list', params: {} });
  check(response, { 'tools/list 200': (r) => r.status === 200 });
  sleep(0.1);
}

export function callTool() {
  const response = rpc({
    jsonrpc: '2.0',
    id: 2,
    method: 'tools/call',
    params: { name: 'getPet', arguments: { petId: '1' } },
  });
  check(response, { 'tools/call 200': (r) => r.status === 200 });
  sleep(0.2);
}
