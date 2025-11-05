import React from "react";
import { Routes, Route } from "react-router-dom";
import Home from "./pages/Home";
import Dashboard from "./pages/Dashboard";

export default function App() {
  return (
    <div className="min-h-screen bg-gray-100 p-4">
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/dashboard/:code" element={<Dashboard />} />
      </Routes>
    </div>
  );
}
