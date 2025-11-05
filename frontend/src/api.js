const baseUrl = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";

export async function fetchDistrict(code, finYear, month, limit = 6) {
  let url = `${baseUrl}/api/district/${encodeURIComponent(code)}`;
  const params = [];
  if (finYear) params.push(`finYear=${encodeURIComponent(finYear)}`);
  if (month) params.push(`month=${encodeURIComponent(month)}`);
  if (limit) params.push(`limit=${encodeURIComponent(limit)}`);
  if (params.length) url += `?${params.join("&")}`;
  const res = await fetch(url);
  if (!res.ok) {
    const text = await res.text();
    throw new Error(`HTTP ${res.status}: ${text}`);
  }
  return res.json();
}

export async function fetchDistricts() {
  const res = await fetch(`${baseUrl}/api/districts`);
  if (!res.ok) throw new Error(`HTTP ${res.status}`);
  return res.json();
}
