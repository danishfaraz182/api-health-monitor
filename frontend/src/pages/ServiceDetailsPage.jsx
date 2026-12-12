import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Database, Gauge, RefreshCw, ShieldAlert, Timer, Zap } from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { incidentsApi, metricsApi, riskApi, servicesApi } from '../services/api';
import { HealthBadge, IncidentStatusBadge, SeverityBadge } from '../components/StatusBadge';
import StatCard from '../components/StatCard';
import { extractApiError, formatDateTime, formatNumber, formatShortTime } from '../utils/formatters';

const TIME_RANGES = [
  { value: '1h', label: 'Last Hour' },
  { value: '24h', label: 'Last 24 Hours' },
  { value: '7d', label: 'Last 7 Days' },
  { value: '30d', label: 'Last 30 Days' },
];

export default function ServiceDetailsPage() {
  const { id } = useParams();
  const [service, setService] = useState(null);
  const [risk, setRisk] = useState(null);
  const [history, setHistory] = useState(null);
  const [incidents, setIncidents] = useState([]);
  const [range, setRange] = useState('24h');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDetails = useCallback(async () => {
    setLoading(true);
    try {
      const [svcData, riskData, histData, incData] = await Promise.all([
        servicesApi.getById(id),
        riskApi.getServiceRisk(id),
        metricsApi.history(id, range),
        incidentsApi.getByService(id),
      ]);
      setService(svcData);
      setRisk(riskData);
      setHistory(histData);
      setIncidents(incData);
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load service details.'));
    } finally {
      setLoading(false);
    }
  }, [id, range]);

  useEffect(() => {
    loadDetails();
  }, [loadDetails]);

  const chartData = useMemo(() => {
    if (!history?.metrics) return [];
    return history.metrics.map((m) => ({
      time: formatShortTime(m.recordedAt),
      responseTimeMs: m.responseTimeMs,
      dbConnectionUsagePct: m.dbConnectionUsagePct,
      timeoutRatePct: m.timeoutRatePct,
      failureRatePct: m.failureRatePct,
      riskScore: m.calculatedRiskScore,
    }));
  }, [history]);

  if (loading && !service) {
    return <div className="text-sm text-slate-400">Loading service telemetry...</div>;
  }

  if (error && !service) {
    return (
      <div className="space-y-4">
        <Link to="/services" className="inline-flex items-center gap-2 text-xs text-blue-400 hover:underline">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to Services
        </Link>
        <div className="p-4 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-sm">{error}</div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div>
          <Link to="/services" className="inline-flex items-center gap-1.5 text-xs text-blue-400 hover:underline mb-2">
            <ArrowLeft className="h-3.5 w-3.5" /> Back to Services
          </Link>
          <div className="flex items-center gap-3 flex-wrap">
            <h1 className="text-xl font-semibold text-slate-100">{service.name}</h1>
            <span className="px-2 py-0.5 rounded bg-[#161e2e] border border-[#283548] text-slate-300 font-mono text-xs">
              {service.environment}
            </span>
            <HealthBadge status={service.healthStatus} />
          </div>
          <p className="text-xs text-slate-400 mt-1 font-mono">{service.serviceUrl}</p>
          {service.description && <p className="text-xs text-slate-400 mt-1">{service.description}</p>}
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          <div className="inline-flex rounded-lg bg-[#111827] border border-[#222d40] p-1">
            {TIME_RANGES.map((r) => (
              <button
                key={r.value}
                type="button"
                onClick={() => setRange(r.value)}
                className={`px-3 py-1.5 rounded-md text-xs font-medium transition-colors ${
                  range === r.value
                    ? 'bg-blue-600 text-white'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {r.label}
              </button>
            ))}
          </div>

          <button
            type="button"
            onClick={loadDetails}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs font-medium bg-[#161e2e] border border-[#283548] text-slate-200 hover:bg-[#1e293d]"
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </button>
        </div>
      </div>

      {/* Live Metric Summary */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-5 gap-4">
        <StatCard
          title="Current Risk Score"
          value={`${service.currentRiskScore}/100`}
          subtitle={`Last checked ${formatDateTime(service.lastMonitoredAt)}`}
          icon={ShieldAlert}
          accentClass={service.currentRiskScore >= 70 ? 'text-red-400' : service.currentRiskScore >= 30 ? 'text-yellow-400' : 'text-emerald-400'}
        />
        <StatCard
          title="Response Time"
          value={`${formatNumber(service.latestResponseTimeMs, 1)} ms`}
          subtitle={`Baseline avg ${formatNumber(history?.baseline?.avgResponseTimeMs, 1)} ms`}
          icon={Zap}
        />
        <StatCard
          title="DB Connection Usage"
          value={`${formatNumber(service.latestDbConnectionUsagePct, 1)}%`}
          subtitle={`Baseline avg ${formatNumber(history?.baseline?.avgDbConnectionUsagePct, 1)}%`}
          icon={Database}
        />
        <StatCard
          title="Timeout Rate"
          value={`${formatNumber(service.latestTimeoutRatePct, 2)}%`}
          subtitle={`Baseline avg ${formatNumber(history?.baseline?.avgTimeoutRatePct, 2)}%`}
          icon={Timer}
        />
        <StatCard
          title="Failure Rate"
          value={`${formatNumber(service.latestFailureRatePct, 2)}%`}
          subtitle={`Baseline avg ${formatNumber(history?.baseline?.avgFailureRatePct, 2)}%`}
          icon={Gauge}
        />
      </div>

      {/* Risk Diagnostics Banner */}
      {risk && (risk.triggeredRules.length > 0 || risk.baselineDeviations.length > 0) && (
        <div className="bg-[#111827] border border-orange-500/30 rounded-xl p-4 space-y-2">
          <h2 className="text-xs font-semibold uppercase tracking-wider text-orange-300">
            Active Risk Signals &amp; Baseline Deviations
          </h2>
          {risk.triggeredRules.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {risk.triggeredRules.map((rule) => (
                <span key={rule} className="px-2.5 py-1 rounded bg-orange-500/15 border border-orange-500/30 text-orange-300 text-xs font-mono">
                  {rule}
                </span>
              ))}
            </div>
          )}
          {risk.baselineDeviations.length > 0 && (
            <ul className="list-disc list-inside text-xs text-slate-300 space-y-1">
              {risk.baselineDeviations.map((dev, i) => (
                <li key={i}>{dev}</li>
              ))}
            </ul>
          )}
        </div>
      )}

      {/* Historical Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">Historical Response Time &amp; Risk Score</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="time" stroke="#64748b" fontSize={11} />
                <YAxis stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Area type="monotone" dataKey="responseTimeMs" name="Response Time (ms)" stroke="#3b82f6" fill="#3b82f6" fillOpacity={0.18} />
                <Area type="monotone" dataKey="riskScore" name="Risk Score" stroke="#f97316" fill="#f97316" fillOpacity={0.12} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">DB Pool, Timeout Rate &amp; Failure Rate (%)</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="time" stroke="#64748b" fontSize={11} />
                <YAxis stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Line type="monotone" dataKey="dbConnectionUsagePct" name="DB Usage (%)" stroke="#eab308" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="timeoutRatePct" name="Timeout Rate (%)" stroke="#f97316" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="failureRatePct" name="Failure Rate (%)" stroke="#ef4444" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Service Incidents */}
      <div className="bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
        <div className="px-5 py-4 border-b border-[#222d40] flex items-center justify-between">
          <h2 className="text-sm font-medium text-slate-200">Recent Incidents for {service.name}</h2>
          <Link to="/incidents" className="text-xs text-blue-400 hover:underline">
            Open Incident Console →
          </Link>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
              <tr>
                <th className="px-4 py-3">Incident ID</th>
                <th className="px-4 py-3">Title</th>
                <th className="px-4 py-3">Severity</th>
                <th className="px-4 py-3">Risk Score</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3">Created</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1e293b]">
              {incidents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-4 py-8 text-center text-slate-500">
                    No incidents recorded for this service.
                  </td>
                </tr>
              ) : (
                incidents.map((inc) => (
                  <tr key={inc.id} className="hover:bg-[#161e2e]/70">
                    <td className="px-4 py-3 font-mono text-blue-400">
                      <Link to={`/incidents?selected=${inc.id}`} className="hover:underline">
                        {inc.incidentCode}
                      </Link>
                    </td>
                    <td className="px-4 py-3 text-slate-200">{inc.title}</td>
                    <td className="px-4 py-3">
                      <SeverityBadge severity={inc.severity} />
                    </td>
                    <td className="px-4 py-3 font-mono text-slate-200">{inc.riskScore}/100</td>
                    <td className="px-4 py-3">
                      <IncidentStatusBadge status={inc.status} />
                    </td>
                    <td className="px-4 py-3 text-slate-400">{formatDateTime(inc.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
