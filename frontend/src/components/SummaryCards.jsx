import React from "react";

function Card({title, value, sub}) {
  return (
    <div className="bg-white p-4 rounded-lg shadow">
      <div className="text-sm text-gray-500">{title}</div>
      <div className="text-2xl font-bold mt-1">{value}</div>
      {sub && <div className="text-sm text-gray-500 mt-1">{sub}</div>}
    </div>
  );
}

export default function SummaryCards({metrics = {}, comparisons = {}}) {
  const people = metrics.peopleWorked ?? 0;
  const persondays = metrics.persondays ?? 0;
  const avgWage = metrics.avgWage ?? 0;
  const pending = (metrics.paymentsPendingPercent ?? 0);

  return (
    <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
      <Card title="Families worked" value={people.toLocaleString()} sub={comparisons.peopleWorked || ""} />
      <Card title="Total workdays" value={persondays.toLocaleString()} sub={comparisons.persondays || ""} />
      <Card title="Avg wage / day" value={`₹${Math.round(avgWage)}`} sub={comparisons.avgWage || ""} />
      <Card title="Payments pending" value={`${Math.round(pending)}%`} sub={comparisons.paymentsPending || ""} />
    </div>
  );
}
