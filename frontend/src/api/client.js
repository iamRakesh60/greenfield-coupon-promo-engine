// Resolves to { ok, data } or { ok: false, error: { error, message } }, and
// never throws, so callers handle a refused request and a dead server alike.
export async function request(url, body) {
  const options = body && {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body)
  };
  try {
    const response = await fetch(url, options);
    const data = await response.json();
    if (response.ok) {
      return { ok: true, data };
    }
    return { ok: false, error: { error: data.error, message: data.message ?? 'Request failed' } };
  } catch {
    return { ok: false, error: { error: 'UNREACHABLE', message: 'Service is not reachable' } };
  }
}
