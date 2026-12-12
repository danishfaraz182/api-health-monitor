import React, { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { CheckCircle2, Clock, FileWarning, Search, Wrench } from 'lucide-react';
import { incidentsApi, servicesApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { IncidentStatusBadge, SeverityBadge } from '../components/StatusBadge';
import { extractApiError, formatDateTime, formatNumber } from '../utils/formatters';

const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const STATUSES = ['OPEN', 'INVESTIGATING', 'RESOLVED'];

export default function IncidentsPage() {
  const { isAdmin } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();

  const [incidents, setIncidents] = useState([]);
  const [services, setServices] = useState([]);
  const [selectedIncident, setSelectedIncident] = useState(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const [severityFilter, setSeverityFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [serviceFilter, setServiceFilter] = useState('');

  const [loading, setLoading] = useState(true);
  const [updatingStatus, setUpdatingStatus] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const fetchIncidents = useCallback(async () => {
    setLoading(true);
    try {
      const params = {};
      if (severityFilter) params.severity = severityFilter;
      if (statusFilter) params.status = statusFilter;
      if (serviceFilter) params.serviceId = serviceFilter;
      const [incData, svcData] = await Promise.all([
        incidentsApi.list(params),
        servicesApi.list(),
      ]);
      setIncidents(incData);
      setServices(svcData);
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to fetch incidents.'));
    } finally {
      setLoading(false);
    }
  }, [severityFilter, statusFilter, serviceFilter]);

  useEffect(() => {
    fetchIncidents();
  }, [fetchIncidents]);

  const openIncidentDetails = useCallback(async (incidentId) => {
    setDetailLoading(true);
    try {
      const detail = await incidentsApi.getById(incidentId);
      setSelectedIncident(detail);
      setSearchParams({ selected: String(incidentId) }, { replace: true });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load incident diagnostics.'));
    } finally {
      setDetailLoading(false);
    }
  }, [setSearchParams]);

  useEffect(() => {
    const selectedParam = searchParams.get('selected');
    if (selectedParam) {
      openIncidentDetails(selectedParam);
    }
  }, [searchParams, openIncidentDetails]);

  const handleStatusChange = async (newStatus) => {
    if (!selectedIncident) return;
    setUpdatingStatus(true);
    try {
      const updated = await incidentsApi.updateStatus(selectedIncident.id, newStatus);
      setSelectedIncident(updated);
      setNotice(`Incident ${updated.incidentCode} marked as ${updated.status}.`);
      await fetchIncidents();
    } catch (err) {
      setError(extractApiError(err, 'Failed to update incident status.'));
    } finally {
      setUpdatingStatus(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold text-slate-100">Incident Management &amp; Root-Cause Diagnostics</h1>
        <p className="text-xs text-slate-400 mt-1">
          Inspect automated risk incidents, observed telemetry evidence, probable causes, and recommended actions.
        </p>
      </div>

      {notice && (
        <div className="p-3 rounded-lg bg-emerald-500/10 border border-emerald-500/30 text-emerald-300 text-sm flex justify-between items-center">
          <span>{notice}</span>
          <button type="button" onClick={() => setNotice('')} className="text-xs underline">
            Dismiss
          </button>
        </div>
      )}

      {error && (
        <div role="alert" className="p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-sm">
          {error}
        </div>
      )}

      {/* Filters */}
      <div className="bg-[#111827] border border-[#222d40] rounded-xl p-4 grid grid-cols-1 sm:grid-cols-3 gap-3">
        <select
          value={severityFilter}
          onChange={(e) => setSeverityFilter(e.target.value)}
          aria-label="Filter by severity"
          className="px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-200"
        >
          <option value="">All Severities</option>
          {SEVERITIES.map((sev) => (
            <option key={sev} value={sev}>
              {sev}
            </option>
          ))}
        </select>

        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          aria-label="Filter by status"
          className="px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-200"
        >
          <option value="">All Statuses</option>
          {STATUSES.map((st) => (
            <option key={st} value={st}>
              {st}
            </option>
          ))}
        </select>

        <select
          value={serviceFilter}
          onChange={(e) => setServiceFilter(e.target.value)}
          aria-label="Filter by service"
          className="px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-200"
        >
          <option value="">All Services</option>
          {services.map((svc) => (
            <option key={svc.id} value={svc.id}>
              {svc.name} ({svc.environment})
            </option>
          ))}
        </select>
      </div>

      {/* Split Layout: Incident List + Detail Inspector */}
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-6">
        <div className="xl:col-span-7 bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
                <tr>
                  <th className="px-4 py-3">Incident ID</th>
                  <th className="px-4 py-3">Affected Service</th>
                  <th className="px-4 py-3">Severity</th>
                  <th className="px-4 py-3">Risk Score</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3">Created</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#1e293b]">
                {loading ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-8 text-center text-slate-400">
                      Loading incidents...
                    </td>
                  </tr>
                ) : incidents.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="px-4 py-8 text-center text-slate-500">
                      No incidents match the active filters.
                    </td>
                  </tr>
                ) : (
                  incidents.map((inc) => {
                    const isSelected = selectedIncident?.id === inc.id;
                    return (
                      <tr
                        key={inc.id}
                        onClick={() => openIncidentDetails(inc.id)}
                        className={`cursor-pointer transition-colors ${
                          isSelected ? 'bg-blue-600/15' : 'hover:bg-[#161e2e]/70'
                        }`}
                      >
                        <td className="px-4 py-3 font-mono text-blue-400">
                          <div>{inc.incidentCode}</div>
                          {inc.simulated && (
                            <span className="text-[10px] text-indigo-300">Simulated</span>
                          )}
                        </td>
                        <td className="px-4 py-3">
                          <div className="font-medium text-slate-200">{inc.serviceName}</div>
                          <div className="text-[11px] text-slate-500">{inc.serviceEnvironment}</div>
                        </td>
                        <td className="px-4 py-3">
                          <SeverityBadge severity={inc.severity} />
                        </td>
                        <td className="px-4 py-3 font-mono text-slate-200">{inc.riskScore}/100</td>
                        <td className="px-4 py-3">
                          <IncidentStatusBadge status={inc.status} />
                        </td>
                        <td className="px-4 py-3 text-slate-400">{formatDateTime(inc.createdAt)}</td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>
        </div>

        {/* Detail Diagnostics Panel */}
        <div className="xl:col-span-5 bg-[#111827] border border-[#222d40] rounded-xl p-5">
          {detailLoading ? (
            <div className="text-sm text-slate-400 py-10 text-center">Loading diagnostic report...</div>
          ) : !selectedIncident ? (
            <div className="text-center py-12 text-slate-500 space-y-2">
              <Search className="h-8 w-8 mx-auto text-slate-600" />
              <p className="text-sm">Select an incident row to inspect root-cause evidence and actions.</p>
            </div>
          ) : (
            <div className="space-y-5">
              <div className="border-b border-[#222d40] pb-4">
                <div className="flex items-center justify-between gap-2 flex-wrap mb-1.5">
                  <span className="font-mono text-xs text-blue-400">{selectedIncident.incidentCode}</span>
                  <div className="flex items-center gap-2">
                    <SeverityBadge severity={selectedIncident.severity} />
                    <IncidentStatusBadge status={selectedIncident.status} />
                  </div>
                </div>
                <h2 className="text-base font-semibold text-slate-100">{selectedIncident.title}</h2>
                <p className="text-xs text-slate-400 mt-1">{selectedIncident.summary}</p>
              </div>

              {isAdmin && (
                <div className="flex items-center gap-2 flex-wrap">
                  {selectedIncident.status !== 'INVESTIGATING' && (
                    <button
                      type="button"
                      disabled={updatingStatus}
                      onClick={() => handleStatusChange('INVESTIGATING')}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-amber-500/15 hover:bg-amber-500/25 text-amber-300 border border-amber-500/30 disabled:opacity-60"
                    >
                      <Wrench className="h-3.5 w-3.5" />
                      Mark Investigating
                    </button>
                  )}
                  {selectedIncident.status !== 'RESOLVED' && (
                    <button
                      type="button"
                      disabled={updatingStatus}
                      onClick={() => handleStatusChange('RESOLVED')}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-emerald-500/15 hover:bg-emerald-500/25 text-emerald-300 border border-emerald-500/30 disabled:opacity-60"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      Resolve Incident
                    </button>
                  )}
                </div>
              )}

              {/* Triggered Rules */}
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">Triggered Rules</h3>
                <div className="flex flex-wrap gap-1.5">
                  {selectedIncident.triggeredRules.map((rule) => (
                    <span key={rule} className="px-2 py-0.5 rounded bg-red-500/10 border border-red-500/30 text-red-300 font-mono text-[11px]">
                      {rule}
                    </span>
                  ))}
                </div>
              </div>

              {/* Detected Metrics */}
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2">Detected Metrics</h3>
                <div className="grid grid-cols-2 gap-2.5 text-xs">
                  <div className="p-2.5 rounded-lg bg-[#0b0f17] border border-[#222d40]">
                    <div className="text-slate-400">Response Time</div>
                    <div className="font-mono text-slate-100 mt-0.5">
                      {formatNumber(selectedIncident.observedResponseTimeMs, 1)} ms
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-[#0b0f17] border border-[#222d40]">
                    <div className="text-slate-400">DB Pool Usage</div>
                    <div className="font-mono text-slate-100 mt-0.5">
                      {formatNumber(selectedIncident.observedDbConnectionUsagePct, 1)}%
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-[#0b0f17] border border-[#222d40]">
                    <div className="text-slate-400">Timeout Rate</div>
                    <div className="font-mono text-slate-100 mt-0.5">
                      {formatNumber(selectedIncident.observedTimeoutRatePct, 2)}%
                    </div>
                  </div>
                  <div className="p-2.5 rounded-lg bg-[#0b0f17] border border-[#222d40]">
                    <div className="text-slate-400">Failure Rate</div>
                    <div className="font-mono text-slate-100 mt-0.5">
                      {formatNumber(selectedIncident.observedFailureRatePct, 2)}%
                    </div>
                  </div>
                </div>
              </div>

              {/* Root-Cause Evidence (Observed Facts) */}
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2 flex items-center gap-1.5">
                  <FileWarning className="h-3.5 w-3.5 text-orange-400" />
                  Observed Root-Cause Evidence
                </h3>
                <div className="space-y-2">
                  {(selectedIncident.evidences || []).map((ev) => (
                    <div key={ev.id} className="p-3 rounded-lg bg-[#0b0f17] border border-[#222d40] text-xs space-y-1">
                      <div className="flex items-center justify-between">
                        <span className="font-medium text-slate-200">{ev.metricName}</span>
                        <span className="text-[10px] font-mono px-1.5 py-0.5 rounded bg-[#161e2e] text-slate-300">
                          {ev.evidenceType}
                        </span>
                      </div>
                      <div className="text-slate-400">
                        Observed: <span className="text-orange-300 font-mono">{ev.observedValue}</span> • Threshold/Baseline:{' '}
                        <span className="text-slate-200 font-mono">{ev.thresholdOrBaseline}</span>
                      </div>
                      <p className="text-slate-300">{ev.description}</p>
                    </div>
                  ))}
                </div>
              </div>

              {/* Possible Causes */}
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-1.5">
                  Possible Causes (Diagnostic Hypotheses)
                </h3>
                <ul className="list-disc list-inside text-xs text-slate-300 space-y-1">
                  {selectedIncident.possibleCauses.map((cause, idx) => (
                    <li key={idx}>{cause}</li>
                  ))}
                </ul>
              </div>

              {/* Recommended Actions */}
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-emerald-400 mb-1.5">
                  Recommended Corrective Actions
                </h3>
                <ul className="list-decimal list-inside text-xs text-slate-200 space-y-1">
                  {selectedIncident.recommendedActions.map((act, idx) => (
                    <li key={idx}>{act}</li>
                  ))}
                </ul>
              </div>

              {/* Incident Timeline */}
              <div className="border-t border-[#222d40] pt-3">
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400 mb-2 flex items-center gap-1.5">
                  <Clock className="h-3.5 w-3.5" /> Incident Timeline
                </h3>
                <div className="space-y-1 text-xs text-slate-300">
                  <div>Created: {formatDateTime(selectedIncident.createdAt)}</div>
                  {selectedIncident.acknowledgedAt && (
                    <div>Investigating started: {formatDateTime(selectedIncident.acknowledgedAt)}</div>
                  )}
                  {selectedIncident.resolvedAt && (
                    <div className="text-emerald-400">Resolved: {formatDateTime(selectedIncident.resolvedAt)}</div>
                  )}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
