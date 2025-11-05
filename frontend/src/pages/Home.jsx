import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";

export default function Home() {
  const [districts, setDistricts] = useState([]);
  const [district, setDistrict] = useState("");
  const [month, setMonth] = useState("Dec");
  const [finYear, setFinYear] = useState("2024-2025");
  const [loading, setLoading] = useState(true);
  const [err, setErr] = useState(null);
  const navigate = useNavigate();

  const MONTHS = ["Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"];
  const baseUrl = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        const res = await fetch(`${baseUrl}/api/districts`);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();
        setDistricts(data || []);
        if (Array.isArray(data) && data.length > 0) {
          setDistrict(data[0].code);
        } else {
          setErr("No districts returned by backend");
        }
      } catch (e) {
        console.error("Failed to load districts:", e);
        setErr("Failed to fetch districts from backend.");
      } finally {
        setLoading(false);
      }
    }
    load();
  }, []);

  function go() {
    if (!district) return alert("Select a district");
    navigate(`/dashboard/${encodeURIComponent(district)}?finYear=${encodeURIComponent(finYear)}&month=${encodeURIComponent(month)}`);
  }

  if (loading) return <div>Loading districts…</div>;
  return (
    <div>
      {err && <div className="text-red-600 mb-3">{err}</div>}
      <div className="bg-white p-6 rounded-lg shadow">
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div>
            <label className="text-sm font-medium">District</label>
            <select value={district} onChange={(e)=>setDistrict(e.target.value)} className="mt-1 block w-full border rounded p-2">
              {districts.map(d=> <option key={d.code} value={d.code}>{d.name} ({d.code})</option>)}
            </select>
          </div>

          <div>
            <label className="text-sm font-medium">Month</label>
            <select value={month} onChange={(e)=>setMonth(e.target.value)} className="mt-1 block w-full border rounded p-2">
              {MONTHS.map(m => <option key={m} value={m}>{m}</option>)}
            </select>
          </div>

          <div>
            <label className="text-sm font-medium">Financial Year</label>
            <input className="mt-1 block w-full border rounded p-2" value={finYear} onChange={(e)=>setFinYear(e.target.value)} />
          </div>
        </div>

        <div className="mt-4 flex gap-2">
          <button onClick={go} className="bg-blue-600 text-white px-4 py-2 rounded">Open Dashboard</button>
          <div className="text-sm text-gray-600 self-center">Choose district + month to open dashboard</div>
        </div>
      </div>

      <div className="mt-6 text-sm text-gray-700">
        <strong>Tip:</strong> the dashboard will fetch data for the selected district & month from backend.
      </div>
    </div>
  );
}
