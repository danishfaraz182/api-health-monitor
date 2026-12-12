import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertOctagon, BarChart3, RefreshCw, ShieldAlert } from 'lucide-react';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { riskApi } from '../services/api';
import StatCard from '../components/StatCard';
import { HealthBadge } from '../components/StatusBadge';
import { extractApiError, formatNumber, getRiskBarColor } from '../utils/formatters';

const BUCKET_COLORS = {
  HEALTHY: '#10b981',
  LOW_RISK: '#eab308',
  MEDIUM_RISK: '#f59e0b',
  HIGH_RISK: '#f97316',
  CRITICAL: '#ef4444',
};

export default function RiskAnalyticsPage() {
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAnalytics = async () => {
    setLoading(true);
    try {
      const data = await riskApi.getOverview();
      setOverview(data);
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load risk analytics.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAnalytics();
  }, []);

  if (loading && !overview) {
    return <div className="text-sm text-slate-400">Computing risk analytics...</div>;
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-slate-100">Predictive Risk Analytics</h1>
          <p className="text-xs text-slate-400 mt-1">
            Cross-service risk distribution, historical scoring trends, and top triggered rules.
          </p>
        </div>
        <button
          type="button"
          onClick={loadAnalytics}
          className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg text-xs font-medium bg-[#161e2e] hover:bg-[#1e293d] text-slate-200 border border-[#283548]"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh Analytics
        </button>
      </div>

      {error && (
        <div role="alert" className="p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-sm">
          {error}
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <StatCard
          title="Average Risk Score"
          value={`${formatNumber(overview?.averageRiskScore ?? 0, 1)} / 100`}
          subtitle="Across all registered services"
          icon={BarChart3}
        />
        <StatCard
          title="High Risk & Critical Services"
          value={overview?.highRiskOrCriticalCount ?? 0}
          subtitle="Services scoring 70+"
          icon={AlertOctagon}
          accentClass="text-orange-400"
        />
        <StatCard
          title="Active Rule Signatures"
          value={overview?.frequentRules?.length ?? 0}
          subtitle="Distinct rules triggered in incidents"
          icon={ShieldAlert}
        />
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Overall Risk Distribution */}
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">Overall Risk Distribution</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={overview?.distribution || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="label" stroke="#64748b" fontSize={11} />
                <YAxis allowDecimals={false} stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Bar dataKey="count" name="Services" radius={[4, 4, 0, 0]}>
                  {(overview?.distribution || []).map((entry) => (
                    <Cell key={entry.category} fill={BUCKET_COLORS[entry.category] || '#3b82f6'} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Service-wise Risk Scores */}
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">Service-wise Risk Scores</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={overview?.serviceScores || []} layout="vertical" margin={{ left: 20 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis type="number" domain={[0, 100]} stroke="#64748b" fontSize={11} />
                <YAxis type="category" dataKey="serviceName" width={135} stroke="#94a3b8" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Bar dataKey="riskScore" name="Risk Score" fill="#3b82f6" radius={[0, 4, 4, 0]}>
                  {(overview?.serviceScores || []).map((svc) => (
                    <Cell
                      key={svc.serviceId}
                      fill={svc.riskScore >= 90 ? '#ef4444' : svc.riskScore >= 70 ? '#f97316' : svc.riskScore >= 30 ? '#eab308' : '#10b981'}
                    />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Historical Risk Trends */}
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">Historical Risk Trend (24h)</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={overview?.historicalRiskTrend || []}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis dataKey="timestampLabel" stroke="#64748b" fontSize={11} />
                <YAxis domain={[0, 100]} stroke="#64748b" fontSize={11} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Legend wrapperStyle={{ fontSize: '12px' }} />
                <Area type="monotone" dataKey="avgRiskScore" name="Avg Risk Score" stroke="#eab308" fill="#eab308" fillOpacity={0.18} />
                <Area type="monotone" dataKey="maxRiskScore" name="Peak Risk Score" stroke="#ef4444" fill="#ef4444" fillOpacity={0.12} />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Frequently Triggered Risk Rules */}
        <div className="bg-[#111827] border border-[#222d40] rounded-xl p-5">
          <h2 className="text-sm font-medium text-slate-200 mb-3">Frequently Triggered Risk Rules</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={overview?.frequentRules || []} layout="vertical" margin={{ left: 30 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#1f2937" />
                <XAxis type="number" allowDecimals={false} stroke="#64748b" fontSize={11} />
                <YAxis type="category" dataKey="ruleName" width={170} stroke="#94a3b8" fontSize={10} />
                <Tooltip contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', fontSize: '12px' }} />
                <Bar dataKey="triggerCount" name="Incidents Triggered" fill="#f97316" radius={[0, 4, 4, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Most Problematic Services Table */}
      <div className="bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
        <div className="px-5 py-4 border-b border-[#222d40]">
          <h2 className="text-sm font-medium text-slate-200">Most Problematic Services</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
              <tr>
                <th className="px-4 py-3">Service</th>
                <th className="px-4 py-3">Environment</th>
                <th className="px-4 py-3">Classification</th>
                <th className="px-4 py-3">Risk Score</th>
                <th className="px-4 py-3">Triggered Rules</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1e293b]">
              {(overview?.mostProblematicServices || []).map((svc) => (
                <tr key={svc.serviceId} className="hover:bg-[#161e2e]/70">
                  <td className="px-4 py-3 font-medium">
                    <Link to={`/services/${svc.serviceId}`} className="text-blue-400 hover:underline">
                      {svc.serviceName}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-400">{svc.environment}</td>
                  <td className="px-4 py-3">
                    <HealthBadge status={svc.classification} />
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center gap-2">
                      <div className="w-20 h-1.5 bg-[#1e293b] rounded-full overflow-hidden">
                        <div
                          className={`h-full ${getRiskBarColor(svc.riskScore)}`}
                          style={{ width: `${svc.riskScore}%` }}
                        />
                      </div>
                      <span className="font-mono text-slate-200">{svc.riskScore}/100</span>
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    {svc.triggeredRules.length === 0 ? (
                      <span className="text-slate-500">None</span>
                    ) : (
                      <div className="flex flex-wrap gap-1">
                        {svc.triggeredRules.map((r) => (
                          <span key={r} className="px-1.5 py-0.5 rounded bg-orange-500/15 text-orange-300 font-mono text-[10px]">
                            {r}
                          </span>
                        ))}
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
