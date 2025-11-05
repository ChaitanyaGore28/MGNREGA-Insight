import React, { useEffect, useRef, useState } from "react";
import { useParams, useLocation, Link } from "react-router-dom";
import html2canvas from "html2canvas";
import jsPDF from "jspdf";
import { fetchDistrict } from "../api";


import {
  Chart as ChartJS,
  LineElement,
  PointElement,
  CategoryScale,
  LinearScale,
  Tooltip,
  Filler,
  Legend,
} from "chart.js";
import { Line } from "react-chartjs-2";

import SummaryCards from "../components/SummaryCards";
import InsightsText from "../components/InsightsText";

ChartJS.register(LineElement, PointElement, CategoryScale, LinearScale, Tooltip, Filler, Legend);

function useQuery() {
  return new URLSearchParams(useLocation().search);
}

export default function Dashboard() {
  const { code } = useParams();
  const query = useQuery();
  const finYear = query.get("finYear");
  const month = query.get("month");

  const [loading, setLoading] = useState(true);
  const [metrics, setMetrics] = useState({});
  const [summary, setSummary] = useState("");
  const [trend, setTrend] = useState([]);
  const [lastUpdated, setLastUpdated] = useState(null);
  const [isGeneratingPdf, setIsGeneratingPdf] = useState(false);

  const chartRef = useRef(null);

  useEffect(() => {
    async function load() {
      setLoading(true);
      try {
        const baseUrl = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
        let url = `${baseUrl}/api/district/${code}`;
        const params = [];

        if (finYear) params.push(`finYear=${encodeURIComponent(finYear)}`);
        if (month) params.push(`month=${encodeURIComponent(month)}`);
        if (params.length > 0) url += `?${params.join("&")}`;

        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();

        if (data && (data.status === "ok" || data.metrics)) {
          setMetrics(data.metrics || {});
          setTrend(data.trend || []);
          setSummary(data.summary || "");
          setLastUpdated(data.lastUpdated || data.metrics?.fetchedAt || new Date().toISOString());
        } else {
          setSummary(data.message || "No data available for selected district/month.");
          setMetrics({});
          setTrend([]);
        }
      } catch (err) {
        console.error("Failed to load district:", err);
        setSummary("Failed to load data from backend. Check console for details.");
      } finally {
        setLoading(false);
      }
    }
    load();
  }, [code, finYear, month]);

  function handleListen(lang = "en-IN") {
    if (!summary) return;
    if ("speechSynthesis" in window) {
      const utter = new SpeechSynthesisUtterance(summary);
      utter.lang = lang;
      window.speechSynthesis.cancel();
      window.speechSynthesis.speak(utter);
    } else alert("TTS not supported.");
  }

  const chartData = {
    labels: trend.map((d) => d.month),
    datasets: [
      {
        label: "Families worked",
        data: trend.map((d) => d.value),
        fill: true,
        backgroundColor: "rgba(37,99,235,0.08)",
        borderColor: "#2563eb",
        pointBackgroundColor: "#1d4ed8",
        pointRadius: 4,
        tension: 0.35,
        borderWidth: 2,
      },
    ],
  };

  const chartOptions = {
    plugins: { legend: { display: false }, tooltip: { enabled: true } },
    scales: {
      x: { grid: { display: false }, ticks: { maxRotation: 0, autoSkip: true } },
      y: {
        grid: { color: "#eef2f7" },
        ticks: {
          callback: (val) => {
            try { return new Intl.NumberFormat("en-IN").format(val); } catch { return val; }
          },
        },
      },
    },
    maintainAspectRatio: false,
  };

  async function downloadReport() {
    const orig = document.querySelector("#report-root");
    if (!orig) {
      alert("Report root not found.");
      return;
    }
    setIsGeneratingPdf(true);
    const styleId = "pdf-capture-override";
    const existing = document.getElementById(styleId);
    if (existing) existing.remove();

    const overrideCss = `
      #report-root, #report-root * { color: #111 !important; background-color: #fff !important; box-shadow:none !important; }
      #report-root svg { fill:#111 !important; stroke:#111 !important; }
      #report-root img { max-width:100% !important; height:auto !important; }
      #report-root { font-family: Arial, Helvetica, sans-serif !important; font-size:12pt !important; }
    `;
    const styleEl = document.createElement("style");
    styleEl.id = styleId; styleEl.appendChild(document.createTextNode(overrideCss));
    document.head.appendChild(styleEl);

    const clone = orig.cloneNode(true);
    const off = document.createElement("div");
    off.style.position = "fixed"; off.style.left = "-9999px"; off.style.top = "0";
    off.style.width = orig.offsetWidth + "px"; off.style.background = "#fff"; off.style.padding = "10px";
    off.appendChild(clone);
    document.body.appendChild(off);

    try {
      await new Promise((r) => requestAnimationFrame(r));
      let chartImageDataUrl = null;
      try {
        if (chartRef && chartRef.current) {
          const chartInstance = chartRef.current?.canvas ? chartRef.current : chartRef.current?.chartInstance || chartRef.current;
          if (chartInstance && typeof chartInstance.toBase64Image === "function") chartImageDataUrl = chartInstance.toBase64Image();
          else if (chartRef.current?.canvas?.toDataURL) chartImageDataUrl = chartRef.current.canvas.toDataURL("image/png");
          else {
            const liveCanvas = document.querySelector("#report-root canvas");
            if (liveCanvas && typeof liveCanvas.toDataURL === "function") chartImageDataUrl = liveCanvas.toDataURL("image/png");
          }
        }
      } catch (e) { console.warn("Chart snapshot failed", e); }

      if (chartImageDataUrl) {
        const cloneCanvas = clone.querySelector("canvas");
        if (cloneCanvas && cloneCanvas.parentNode) {
          const img = document.createElement("img");
          img.src = chartImageDataUrl;
          img.style.maxWidth = "100%";
          cloneCanvas.parentNode.replaceChild(img, cloneCanvas);
        }
      }

      const canvas = await html2canvas(clone, { scale: 2, useCORS: true, allowTaint: true, logging: false, imageTimeout: 15000 });
      const imgData = canvas.toDataURL("image/png");
      const pdf = new jsPDF("landscape", "pt", "a4");
      const pdfWidth = pdf.internal.pageSize.getWidth();
      const imgProps = pdf.getImageProperties(imgData);
      const pdfHeight = (imgProps.height * pdfWidth) / imgProps.width;
      pdf.addImage(imgData, "PNG", 0, 0, pdfWidth, pdfHeight);
      const districtDisplayName = metrics.districtName || code;
      pdf.save(`${districtDisplayName}_report.pdf`);
    } catch (err) {
      console.error("PDF generation failed:", err);
      alert("Failed to generate PDF. Try browser print.");
    } finally {
      if (off && off.parentNode) off.parentNode.removeChild(off);
      const s = document.getElementById(styleId); if (s) s.parentNode.removeChild(s);
      setIsGeneratingPdf(false);
    }
  }

  if (loading) {
    return <div className="min-h-screen flex items-center justify-center">Loading…</div>;
  }

  const districtDisplayName = metrics.districtName || code;
  const lastUpdatedText = lastUpdated
    ? new Date(lastUpdated).toLocaleString("en-IN", {
        day: "numeric",
        month: "short",
        year: "numeric",
        hour: "numeric",
        minute: "2-digit",
      })
    : "N/A";

  return (
    <div className="h-full w-screen p-6 mx-auto">
      <header className="mb-4 flex items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">
            District: <span className="text-blue-700">{districtDisplayName}</span>
          </h1>
          <p className="text-sm text-gray-600 mt-1">
            Simple MGNREGA performance snapshot — plain language & visual summary.
          </p>
        </div>

        <div className="flex flex-col items-end gap-2">
          <div className="text-xs text-gray-500">Last updated</div>
          <div className="text-sm font-medium text-gray-700">{lastUpdatedText}</div>
        </div>
      </header>

      <div id="report-root">
        <main className="space-y-4">
          <div className="bg-white p-4 rounded-lg shadow flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
            <div className="flex-1">
              <div className="text-sm text-gray-700">{summary || "No summary available."}</div>
            </div>

            <div className="flex items-center gap-2">
              <button
                onClick={() => handleListen("en-IN")}
                className="bg-blue-600 text-white px-3 py-2 rounded-lg text-sm"
              >
                Listen
              </button>
              <button
                onClick={() => handleListen("hi-IN")}
                className="bg-blue-50 text-blue-700 border px-3 py-2 rounded-lg text-sm"
              >
                सुनें
              </button>
              <button
                onClick={downloadReport}
                disabled={isGeneratingPdf}
                className={`px-3 py-2 rounded-lg text-sm ${
                  isGeneratingPdf ? "bg-gray-400" : "bg-green-600 text-white"
                }`}
              >
                {isGeneratingPdf ? "Generating..." : "Download PDF"}
              </button>
              <Link
                to="/"
                className="bg-white border px-3 py-2 rounded-lg text-sm text-gray-700"
              >
                ← Back
              </Link>
            </div>
          </div>

          <section>
            <SummaryCards metrics={metrics} comparisons={{}} />
          </section>
          <section>
            <InsightsText summary={summary} />
          </section>

          <section className="bg-white p-4 rounded-lg shadow h-64">
            <h3 className="font-semibold mb-3">Workdays over time</h3>
            <div className="w-full h-48">
              <Line ref={chartRef} data={chartData} options={chartOptions} />
            </div>
          </section>

          <section className="bg-white p-4 rounded-lg shadow">
            <h3 className="font-semibold mb-2">What to do with this data</h3>
            <ul className="list-disc pl-5 text-sm text-gray-700">
              <li>Share this report with your Panchayat officer or local NGO.</li>
              <li>If payments are pending, ask the local office for a status update.</li>
              <li>Use the "Back" button to check other districts.</li>
            </ul>
          </section>
        </main>
      </div>
    </div>
  );
}
