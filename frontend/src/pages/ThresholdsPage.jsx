import React, { useEffect, useMemo, useState } from 'react';
import { Save, Sliders } from 'lucide-react';
import { thresholdsApi } from '../services/api';
import { extractApiError } from '../utils/formatters';

export default function ThresholdsPage() {
  const [policies, setPolicies] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [form, setForm] = useState({
    configName: 'Default Enterprise Policy',
    maxResponseTimeMs: 500,
    maxDbConnectionUsagePct: 80,
    maxTimeoutRatePct: 5,
    maxFailureRatePct: 5,
    weightResponseTime: 25,
    weightDbConnection: 25,
    weightTimeoutRate: 30,
    weightFailureRate: 20,
    incidentRiskThreshold: 50,
    criticalRiskThreshold: 90,
    active: true,
  });

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadThresholds = async () => {
    setLoading(true);
    try {
      const data = await thresholdsApi.list();
      setPolicies(data);
      const active = data.find((t) => t.active) || data[0];
      if (active) {
        setSelectedId(active.id);
        setForm({
          configName: active.configName,
          maxResponseTimeMs: active.maxResponseTimeMs,
          maxDbConnectionUsagePct: active.maxDbConnectionUsagePct,
          maxTimeoutRatePct: active.maxTimeoutRatePct,
          maxFailureRatePct: active.maxFailureRatePct,
          weightResponseTime: active.weightResponseTime,
          weightDbConnection: active.weightDbConnection,
          weightTimeoutRate: active.weightTimeoutRate,
          weightFailureRate: active.weightFailureRate,
          incidentRiskThreshold: active.incidentRiskThreshold,
          criticalRiskThreshold: active.criticalRiskThreshold,
          active: active.active,
        });
      }
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load threshold policies.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadThresholds();
  }, []);

  const weightSum = useMemo(
    () =>
      Number(form.weightResponseTime || 0) +
      Number(form.weightDbConnection || 0) +
      Number(form.weightTimeoutRate || 0) +
      Number(form.weightFailureRate || 0),
    [form]
  );

  const validate = () => {
    if (form.maxResponseTimeMs < 50 || form.maxResponseTimeMs > 30000) {
      return 'Max response time must be between 50 and 30000 ms.';
    }
    if (form.maxDbConnectionUsagePct < 10 || form.maxDbConnectionUsagePct > 100) {
      return 'Max DB connection usage must be between 10% and 100%.';
    }
    if (form.maxTimeoutRatePct < 0.1 || form.maxTimeoutRatePct > 100) {
      return 'Max timeout rate must be between 0.1% and 100%.';
    }
    if (form.maxFailureRatePct < 0.1 || form.maxFailureRatePct > 100) {
      return 'Max failure rate must be between 0.1% and 100%.';
    }
    if (weightSum !== 100) {
      return `Risk scoring weights must sum to 100 (currently ${weightSum}).`;
    }
    if (form.incidentRiskThreshold < 10 || form.incidentRiskThreshold > 100) {
      return 'Incident risk threshold must be between 10 and 100.';
    }
    if (form.criticalRiskThreshold < form.incidentRiskThreshold || form.criticalRiskThreshold > 100) {
      return 'Critical risk threshold must be >= incident threshold and <= 100.';
    }
    return null;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    const validationError = validate();
    if (validationError) {
      setError(validationError);
      return;
    }

    setSaving(true);
    try {
      const payload = {
        ...form,
        maxResponseTimeMs: Number(form.maxResponseTimeMs),
        maxDbConnectionUsagePct: Number(form.maxDbConnectionUsagePct),
        maxTimeoutRatePct: Number(form.maxTimeoutRatePct),
        maxFailureRatePct: Number(form.maxFailureRatePct),
        weightResponseTime: Number(form.weightResponseTime),
        weightDbConnection: Number(form.weightDbConnection),
        weightTimeoutRate: Number(form.weightTimeoutRate),
        weightFailureRate: Number(form.weightFailureRate),
        incidentRiskThreshold: Number(form.incidentRiskThreshold),
        criticalRiskThreshold: Number(form.criticalRiskThreshold),
      };

      if (selectedId) {
        await thresholdsApi.update(selectedId, payload);
        setSuccess('Threshold configuration updated in MySQL.');
      } else {
        await thresholdsApi.create(payload);
        setSuccess('New threshold configuration saved.');
      }
      await loadThresholds();
    } catch (err) {
      setError(extractApiError(err, 'Failed to save threshold configuration.'));
    } finally {
      setSaving(false);
    }
  };

  const updateField = (key, value) => {
    setForm((prev) => ({ ...prev, [key]: value }));
  };

  if (loading) {
    return <div className="text-sm text-slate-400">Loading risk threshold configuration...</div>;
  }

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex items-center justify-between gap-4 flex-wrap">
        <div>
          <h1 className="text-xl font-semibold text-slate-100 flex items-center gap-2">
            <Sliders className="h-5 w-5 text-blue-400" />
            Threshold &amp; Risk Weight Configuration
          </h1>
          <p className="text-xs text-slate-400 mt-1">
            Administrator-only controls governing rule thresholds, scoring weights, and automated incident triggers.
          </p>
        </div>

        {policies.length > 0 && (
          <select
            value={selectedId || ''}
            onChange={(e) => {
              const id = Number(e.target.value);
              const found = policies.find((p) => p.id === id);
              if (found) {
                setSelectedId(found.id);
                setForm({ ...found });
              }
            }}
            className="px-3 py-2 rounded-lg bg-[#111827] border border-[#283548] text-xs text-slate-200"
          >
            {policies.map((p) => (
              <option key={p.id} value={p.id}>
                {p.configName} {p.active ? '(Active)' : ''}
              </option>
            ))}
          </select>
        )}
      </div>

      {error && (
        <div role="alert" className="p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-sm">
          {error}
        </div>
      )}

      {success && (
        <div role="status" className="p-3 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 text-sm">
          {success}
        </div>
      )}

      <form onSubmit={handleSubmit} className="bg-[#111827] border border-[#222d40] rounded-xl p-6 space-y-6">
        <div>
          <label className="block text-xs font-medium text-slate-300 mb-1.5">Policy Name</label>
          <input
            type="text"
            value={form.configName}
            onChange={(e) => updateField('configName', e.target.value)}
            className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100"
          />
        </div>

        <div>
          <h2 className="text-sm font-medium text-slate-200 mb-3">Metric Breach Thresholds</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs text-slate-400 mb-1">Max Response Time (ms)</label>
              <input
                type="number"
                step="10"
                value={form.maxResponseTimeMs}
                onChange={(e) => updateField('maxResponseTimeMs', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Max DB Connection Usage (%)</label>
              <input
                type="number"
                step="1"
                value={form.maxDbConnectionUsagePct}
                onChange={(e) => updateField('maxDbConnectionUsagePct', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Max Timeout Rate (%)</label>
              <input
                type="number"
                step="0.5"
                value={form.maxTimeoutRatePct}
                onChange={(e) => updateField('maxTimeoutRatePct', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Max Request Failure Rate (%)</label>
              <input
                type="number"
                step="0.5"
                value={form.maxFailureRatePct}
                onChange={(e) => updateField('maxFailureRatePct', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
          </div>
        </div>

        <div>
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-sm font-medium text-slate-200">Risk Scoring Weights</h2>
            <span
              className={`text-xs font-mono px-2.5 py-0.5 rounded-full border ${
                weightSum === 100
                  ? 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30'
                  : 'bg-red-500/15 text-red-400 border-red-500/30'
              }`}
            >
              Total Weight: {weightSum} / 100
            </span>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            <div>
              <label className="block text-xs text-slate-400 mb-1">Response Time</label>
              <input
                type="number"
                value={form.weightResponseTime}
                onChange={(e) => updateField('weightResponseTime', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">DB Connections</label>
              <input
                type="number"
                value={form.weightDbConnection}
                onChange={(e) => updateField('weightDbConnection', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Timeout Rate</label>
              <input
                type="number"
                value={form.weightTimeoutRate}
                onChange={(e) => updateField('weightTimeoutRate', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Failure Rate</label>
              <input
                type="number"
                value={form.weightFailureRate}
                onChange={(e) => updateField('weightFailureRate', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
          </div>
        </div>

        <div>
          <h2 className="text-sm font-medium text-slate-200 mb-3">Incident Generation Thresholds</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs text-slate-400 mb-1">Auto-Incident Trigger Score (10–100)</label>
              <input
                type="number"
                value={form.incidentRiskThreshold}
                onChange={(e) => updateField('incidentRiskThreshold', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
            <div>
              <label className="block text-xs text-slate-400 mb-1">Critical Severity Score (20–100)</label>
              <input
                type="number"
                value={form.criticalRiskThreshold}
                onChange={(e) => updateField('criticalRiskThreshold', e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 font-mono"
              />
            </div>
          </div>
        </div>

        <div className="flex justify-end pt-2">
          <button
            type="submit"
            disabled={saving}
            className="inline-flex items-center gap-2 px-5 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-500 disabled:opacity-60 text-white text-xs font-medium transition-colors"
          >
            <Save className="h-4 w-4" />
            {saving ? 'Saving Policy...' : 'Save Configuration'}
          </button>
        </div>
      </form>
    </div>
  );
}
