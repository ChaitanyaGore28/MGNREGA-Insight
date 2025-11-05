import React from "react";

export default function InsightsText({summary}) {
  return (
    <div className="bg-white p-4 rounded-lg shadow">
      <h3 className="font-semibold mb-2">Summary</h3>
      <div className="text-sm text-gray-700">{summary}</div>
    </div>
  );
}
