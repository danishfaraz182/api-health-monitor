import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Clock,
  Flame,
  RefreshCw,
  Server,
  ShieldAlert,
  XCircle,
} from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { dashboardApi } from '../services/api';
import StatCard from '../components/StatCard';
import { HealthBadge, IncidentStatusBadge, SeverityBadge } from '../components/StatusBadge';
import { extractApiError, formatDateTime, formatNumber, getRiskBarColor } from '../utils/formatters';

const DEFAULT_POLL_MS = Number(import.meta.env.VITE_POLL_INTERVAL_MS || 15000);

const BUCKET_COLORS = {
  HEALTHY: '#10b981',
  LOW_RISK: '#eab308',
  MEDIUM_RISK: '#f59e0b',
  HIGH_RISK: '#f97316',
  CRITICAL: '#ef4444',
};

export default function DashboardPage() {
  const [overview, setOverview] = useState(null);
  const [services, setServices] = useState([]);
  const [recentIncidents, setRecentIncidents] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [pollIntervalMs, setPollIntervalMs] = useState(DEFAULT_POLL_MS);

  const fetchDashboard = useCallback(async (isManual = false) => {
    if (isManual) setRefreshing(true);
    try {
      const [ov, svcs, incs] = await Promise.all([
        dashboardApi.getOverview(),
        dashboardApi.getServices(),
        dashboardApi.getRecentIncidents(),
      ]);
      setOverview(ov);
      setServices(svcs);
      setRecentIncidents(incs);
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load dashboard telemetry.'));
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchDashboard(false);
  }, [fetchDashboard]);

  useEffect(() => {
    if (!pollIntervalMs || pollIntervalMs <= 0) return undefined;
    const timer = setInterval(() => {
      fetchDashboard(false);
    }, pollIntervalMs);
    return () => clearInterval(timer);
  }, [pollIntervalMs, fetchDashboard]);

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-64 bg-[#161e2e] rounded animate-pulse" />
        <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div key={idx} className="h-28 bg-[#111827] border border-[#222d40] rounded-xl animate-pulse" />
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Header & Controls */}
      <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div>
          <div className="flex items-center gap-3 flex-wrap">
            <h1 className="text-xl font-semibold text-slate-100">System Health Overview</h1>
            {overview?.overallSystemHealth && <HealthBadge status={overview.overallSystemHealth} />}
            {overview?.containsSimulatedData && (
              <span className="px-2.5 py-0.5 rounded-full text-xs font-medium bg-indigo-500/15 text-indigo-300 border border-indigo-500/30">
                Includes Simulated Demo Metrics
              </span>
            )}
          </div>
          <div className="mt-1.5 flex flex-wrap items-center gap-4 text-xs text-slate-400">
            <span className="flex items-center gap-1.5">
              <Clock className="h-3.5 w-3.5 text-slate-500" />
              Last updated: <span className="text-slate-200">{formatDateTime(overview?.lastUpdatedAt)}</span>
            </span>
            <span className="flex items-center gap-1.5">
              <Activity className="h-3.5 w-3.5 text-slate-500" />
              Latest monitoring activity:{' '}
              <span className="text-slate-200">{formatDateTime(overview?.latestMonitoringActivityAt)}</span>
            </span>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <label className="flex items-center gap-2 text-xs text-slate-400 bg-[#111827] border border-[#222d40] rounded-lg px-3 py-2">
            <span>Auto-refresh</span>
            <select
              value={pollIntervalMs}
              onChange={(e) => setPollIntervalMs(Number(e.target.value))}
              className="bg-transparent text-slate-200 focus:outline-none"
            >
              <option value={5000} className="bg-[#111827]">5s</option>
              <option value={15000} className="bg-[#111827]">15s</option>
              <option value={30000} className="bg-[#111827]">30s</option>
              <option value={60000} className="bg-[#111827]">60s</option>
              <option value={0} className="bg-[#111827]">Paused</option>
            </select>
          </label>

          <button
            type="button"
            onClick={() => fetchDashboard(true)}
            disabled={refreshing}
            className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg text-xs font-medium bg-[#161e2e] hover:bg-[#1e293d] text-slate-200 border border-[#283548] transition-colors disabled:opacity-60"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${refreshing ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        </div>
      </div>

      {error && (
        <div role="alert" className="p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-sm">
          {error}
        </div>
      )}

      {/* 6 Summary Cards */}
      <div className="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-4">
        <StatCard
          title="Total Services"
          value={overview?.totalServices ?? 0}
          subtitle={`Avg risk ${formatNumber(overview?.averageRiskScore ?? 0, 1)}/100`}
          icon={Server}
        />
        <StatCard
          title="Healthy"
          value={overview?.healthyServices ?? 0}
          subtitle="Risk score 0–29"
          icon={CheckCircle2}
          accentClass="text-emerald-400"
        />
        <StatCard
          title="Warning"
          value={overview?.warningServices ?? 0}
          subtitle="Low / Med / High risk"
          icon={AlertTriangle}
          accentClass="text-yellow-400"
        />
        <StatCard
          title="Critical"
          value={overview?.criticalServices ?? 0}
          subtitle="Risk score 90–100"
          icon={Flame}
          accentClass="text-red-400"
        />
        <StatCard
          title="Down"
          value={overview?.downServices ?? 0}
          subtitle="Unreachable endpoints"
          icon={XCircle}
          accentClass="text-red-500"
        />
        <StatCard
          title="Open Incidents"
          value={overview?.openIncidents ?? 0}
          subtitle="Open + Investigating"
          icon={ShieldAlert}
          accentClass="text-orange-400"
        />
      </div>

      {/* 4 Recharts Graphs */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-1">API Response-Time Trend (ms)</h2>
          <p className="text-xs text-slate-400 mb-4">Aggregated latency across monitored services (24h)</p>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={overview?.metricsTrend || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="timestampLabel" stroke="#64748b" fontSize={11} />
                <YAxis stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Area type="monotone" dataKey="avgResponseTimeMs" name="Avg Latency (ms)" stroke="#3b82f6" fill="#3b82f6" fillOpacity={0.18} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-1">Database Connection Usage (%)</h2>
          <p className="text-xs text-slate-400 mb-4">Average DB pool utilization over time</p>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={overview?.metricsTrend || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="timestampLabel" stroke="#64748b" fontSize={11} />
                <YAxis domain={[0, 100]} stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Area type="monotone" dataKey="avgDbConnectionUsagePct" name="DB Pool Usage (%)" stroke="#eab308" fill="#eab308" fillOpacity={0.18} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-1">Request Failure &amp; Timeout Rate (%)</h2>
          <p className="text-xs text-slate-400 mb-4">Error and timeout rate progression</p>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={overview?.metricsTrend || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="timestampLabel" stroke="#64748b" fontSize={11} />
                <YAxis stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Line type="monotone" dataKey="avgFailureRatePct" name="Failure Rate (%)" stroke="#ef4444" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="avgTimeoutRatePct" name="Timeout Rate (%)" stroke="#f97316" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-1">Service Risk-Score Distribution</h2>
          <p className="text-xs text-slate-400 mb-4">Services grouped by risk classification</p>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={overview?.riskDistribution || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="label" stroke="#64748b" fontSize={11} />
                <YAxis allowDecimals={false} stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Bar dataKey="count" name="Services" radius={[4, 4, 0, 0]}>
                  {(overview?.riskDistribution || []).map((entry) => (
                    <Cell key={entry.category} fill={BUCKET_COLORS[entry.category] || '#3b82f6'} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Tables: Service Health & Recent Incidents */}
      <div className="grid grid-cols-1 xl:grid-cols-2 gap-6">
        <div className="bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
          <div className="px-5 py-4 border-b border-[#222d40] flex items-center justify-between">
            <h2 className="text-sm font-medium text-slate-200">Service Health Matrix</h2>
            <Link to="/services" className="text-xs text-blue-400 hover:text-blue-300">
              Manage Services →
            </Link>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
                <tr>
                  <th className="px-4 py-3">Service</th>
                  <th className="px-4 py-3">Env</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Latency</th>
                  <th className="px-4 py-3">Risk</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1e293b]">
                {services.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                      No services registered yet.
                    </td>
                  </tr>
                ) : (
                  services.map((svc) => (
                    <tr key={svc.id} className="hover:bg-[#161e2e]/70">
                      <td className="px-4 py-3 font-medium text-slate-200">
                        <Link to={`/services/${svc.id}`} className="hover:text-blue-400">
                          {svc.name}
                        </Link>
                      </td>
                      <td className="px-4 py-3 text-slate-400">{svc.environment}</td>
                      <td className="px-4 py-3">
                        <HealthBadge status={svc.healthStatus} />
                      </td>
                      <td className="px-4 py-3 font-mono text-slate-300">
                        {formatNumber(svc.latestResponseTimeMs, 0)} ms
                      </td>
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-2">
                          <div className="w-16 h-1.5 bg-[#1e293b] rounded-full overflow-hidden">
                            <div
                              className={`h-full ${getRiskBarColor(svc.currentRiskScore)}`}
                              style={{ width: `${svc.currentRiskScore}%` }}
                            />
                          </div>
                          <span className="font-mono text-slate-300">{svc.currentRiskScore}</span>
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
          <div className="px-5 py-4 border-b border-[#222d40] flex items-center justify-between">
            <h2 className="text-sm font-medium text-slate-200">Recent Incidents</h2>
            <Link to="/incidents" className="text-xs text-blue-400 hover:text-blue-300">
              View All Incidents →
            </Link>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
                <tr>
                  <th className="px-4 py-3">Incident</th>
                  <th className="px-4 py-3">Service</th>
                  <th className="px-4 py-3">Severity</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1e293b]">
                {recentIncidents.length === 0 ? (
                  <tr>
                    <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                      No incidents generated yet.
                    </td>
                  </tr>
                ) : (
                  recentIncidents.map((inc) => (
                    <tr key={inc.id} className="hover:bg-[#161e2e]/70">
                      <td className="px-4 py-3 font-mono text-blue-400">
                        <Link to={`/incidents?selected=${inc.id}`} className="hover:underline">
                          {inc.incidentCode}
                        </Link>
                      </td>
                      <td className="px-4 py-3 text-slate-200">{inc.serviceName}</td>
                      <td className="px-4 py-3">
                        <SeverityBadge severity={inc.severity} />
                      </td>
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
    </div>
  );
}
