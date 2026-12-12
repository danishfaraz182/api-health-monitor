import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ExternalLink, Pencil, Plus, Search, Trash2, X } from 'lucide-react';
import { servicesApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import { HealthBadge } from '../components/StatusBadge';
import { extractApiError, formatDateTime, formatNumber, getRiskBarColor } from '../utils/formatters';

const ENVIRONMENTS = ['PRODUCTION', 'STAGING', 'DEVELOPMENT', 'QA'];
const HEALTH_STATUSES = ['HEALTHY', 'LOW_RISK', 'MEDIUM_RISK', 'HIGH_RISK', 'CRITICAL', 'DOWN'];

const EMPTY_FORM = {
  name: '',
  serviceUrl: '',
  environment: 'PRODUCTION',
  description: '',
};

export default function ServicesPage() {
  const { isAdmin } = useAuth();
  const [services, setServices] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [search, setSearch] = useState('');
  const [envFilter, setEnvFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editingService, setEditingService] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const fetchServices = useCallback(async () => {
    setLoading(true);
    try {
      const params = {};
      if (search.trim()) params.search = search.trim();
      if (envFilter) params.environment = envFilter;
      if (statusFilter) params.status = statusFilter;
      const data = await servicesApi.list(params);
      setServices(data);
      setError('');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load services.'));
    } finally {
      setLoading(false);
    }
  }, [search, envFilter, statusFilter]);

  useEffect(() => {
    fetchServices();
  }, [fetchServices]);

  const openCreateModal = () => {
    setEditingService(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setModalOpen(true);
  };

  const openEditModal = (svc) => {
    setEditingService(svc);
    setForm({
      name: svc.name,
      serviceUrl: svc.serviceUrl,
      environment: svc.environment,
      description: svc.description || '',
    });
    setFormError('');
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!form.name.trim() || form.name.trim().length < 2) {
      setFormError('Service name must be at least 2 characters.');
      return;
    }
    if (!/^https?:\/\/.+/.test(form.serviceUrl.trim())) {
      setFormError('Service URL must begin with http:// or https://.');
      return;
    }

    setSaving(true);
    try {
      if (editingService) {
        await servicesApi.update(editingService.id, form);
        setNotice(`Updated service "${form.name.trim()}".`);
      } else {
        await servicesApi.create(form);
        setNotice(`Registered service "${form.name.trim()}".`);
      }
      setModalOpen(false);
      await fetchServices();
    } catch (err) {
      setFormError(extractApiError(err, 'Failed to save service.'));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await servicesApi.remove(deleteTarget.id);
      setNotice(`Deleted service "${deleteTarget.name}".`);
      setDeleteTarget(null);
      await fetchServices();
    } catch (err) {
      setError(extractApiError(err, 'Failed to delete service.'));
      setDeleteTarget(null);
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-slate-100">Monitored Services</h1>
          <p className="text-xs text-slate-400 mt-1">
            Register backend APIs, inspect live health status, and drill into telemetry history.
          </p>
        </div>
        {isAdmin && (
          <button
            type="button"
            onClick={openCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-blue-600 hover:bg-blue-500 text-white text-xs font-medium transition-colors"
          >
            <Plus className="h-4 w-4" />
            Add Service
          </button>
        )}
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

      {/* Search & Filters */}
      <div className="bg-[#111827] border border-[#222d40] rounded-xl p-4 flex flex-col md:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-slate-500 absolute left-3 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search by service name or endpoint URL..."
            className="w-full pl-9 pr-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100 placeholder-slate-500 focus:outline-none focus:border-blue-500"
          />
        </div>

        <select
          value={envFilter}
          onChange={(e) => setEnvFilter(e.target.value)}
          aria-label="Filter by environment"
          className="px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-200 focus:outline-none focus:border-blue-500"
        >
          <option value="">All Environments</option>
          {ENVIRONMENTS.map((env) => (
            <option key={env} value={env}>
              {env}
            </option>
          ))}
        </select>

        <select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          aria-label="Filter by health status"
          className="px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-200 focus:outline-none focus:border-blue-500"
        >
          <option value="">All Health Statuses</option>
          {HEALTH_STATUSES.map((st) => (
            <option key={st} value={st}>
              {st.replace('_', ' ')}
            </option>
          ))}
        </select>
      </div>

      {/* Table */}
      <div className="bg-[#111827] border border-[#222d40] rounded-xl overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-[#0f1623] text-slate-400 uppercase tracking-wider">
              <tr>
                <th className="px-4 py-3">Service Name</th>
                <th className="px-4 py-3">Environment</th>
                <th className="px-4 py-3">Current Status</th>
                <th className="px-4 py-3">Latest Response Time</th>
                <th className="px-4 py-3">Risk Score</th>
                <th className="px-4 py-3">Last Monitored</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#1e293b]">
              {loading ? (
                <tr>
                  <td colSpan={7} className="px-4 py-8 text-center text-slate-400">
                    Loading services...
                  </td>
                </tr>
              ) : services.length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-4 py-8 text-center text-slate-500">
                    No matching services found.
                  </td>
                </tr>
              ) : (
                services.map((svc) => (
                  <tr key={svc.id} className="hover:bg-[#161e2e]/70">
                    <td className="px-4 py-3.5">
                      <Link to={`/services/${svc.id}`} className="font-medium text-slate-100 hover:text-blue-400">
                        {svc.name}
                      </Link>
                      <div className="text-[11px] text-slate-500 truncate max-w-xs">{svc.serviceUrl}</div>
                    </td>
                    <td className="px-4 py-3.5">
                      <span className="px-2 py-0.5 rounded bg-[#161e2e] border border-[#283548] text-slate-300 font-mono text-[11px]">
                        {svc.environment}
                      </span>
                    </td>
                    <td className="px-4 py-3.5">
                      <HealthBadge status={svc.healthStatus} />
                    </td>
                    <td className="px-4 py-3.5 font-mono text-slate-200">
                      {formatNumber(svc.latestResponseTimeMs, 1)} ms
                    </td>
                    <td className="px-4 py-3.5">
                      <div className="flex items-center gap-2">
                        <div className="w-20 h-1.5 bg-[#1e293b] rounded-full overflow-hidden">
                          <div
                            className={`h-full ${getRiskBarColor(svc.currentRiskScore)}`}
                            style={{ width: `${svc.currentRiskScore}%` }}
                          />
                        </div>
                        <span className="font-mono text-slate-200">{svc.currentRiskScore}/100</span>
                      </div>
                    </td>
                    <td className="px-4 py-3.5 text-slate-400">{formatDateTime(svc.lastMonitoredAt)}</td>
                    <td className="px-4 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1.5">
                        <Link
                          to={`/services/${svc.id}`}
                          className="p-1.5 rounded-lg text-slate-300 hover:text-blue-400 hover:bg-[#1e293d]"
                          title="Open service details"
                        >
                          <ExternalLink className="h-4 w-4" />
                        </Link>
                        {isAdmin && (
                          <>
                            <button
                              type="button"
                              onClick={() => openEditModal(svc)}
                              className="p-1.5 rounded-lg text-slate-300 hover:text-amber-300 hover:bg-[#1e293d]"
                              title="Edit service"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => setDeleteTarget(svc)}
                              className="p-1.5 rounded-lg text-slate-300 hover:text-red-400 hover:bg-[#1e293d]"
                              title="Delete service"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="w-full max-w-lg bg-[#111827] border border-[#283548] rounded-xl p-6 shadow-2xl">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-semibold text-slate-100">
                {editingService ? 'Edit Service' : 'Register New Service'}
              </h2>
              <button type="button" onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-slate-200">
                <X className="h-5 w-5" />
              </button>
            </div>

            {formError && (
              <div className="mb-4 p-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-300 text-xs">
                {formError}
              </div>
            )}

            <form onSubmit={handleSave} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Service Name</label>
                <input
                  type="text"
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  placeholder="Checkout API"
                  className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Health Endpoint URL</label>
                <input
                  type="url"
                  value={form.serviceUrl}
                  onChange={(e) => setForm({ ...form, serviceUrl: e.target.value })}
                  placeholder="https://api.example.com/health"
                  className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Environment</label>
                <select
                  value={form.environment}
                  onChange={(e) => setForm({ ...form, environment: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100"
                >
                  {ENVIRONMENTS.map((env) => (
                    <option key={env} value={env}>
                      {env}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-300 mb-1">Description</label>
                <textarea
                  rows={3}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  placeholder="Optional service summary and ownership notes"
                  className="w-full px-3 py-2 rounded-lg bg-[#0b0f17] border border-[#283548] text-sm text-slate-100"
                />
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="px-4 py-2 rounded-lg text-xs font-medium text-slate-300 bg-[#161e2e] border border-[#283548]"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="px-4 py-2 rounded-lg text-xs font-medium text-white bg-blue-600 hover:bg-blue-500 disabled:opacity-60"
                >
                  {saving ? 'Saving...' : editingService ? 'Save Changes' : 'Create Service'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {deleteTarget && (
        <div className="fixed inset-0 z-50 bg-black/70 flex items-center justify-center p-4">
          <div className="w-full max-w-md bg-[#111827] border border-[#283548] rounded-xl p-6 shadow-2xl">
            <h2 className="text-base font-semibold text-slate-100 mb-2">Delete Service</h2>
            <p className="text-sm text-slate-300 mb-5">
              Are you sure you want to delete <span className="font-semibold text-white">{deleteTarget.name}</span> ({deleteTarget.environment})?
              All historical metrics and incidents linked to this service will also be removed.
            </p>
            <div className="flex justify-end gap-3">
              <button
                type="button"
                onClick={() => setDeleteTarget(null)}
                className="px-4 py-2 rounded-lg text-xs font-medium text-slate-300 bg-[#161e2e] border border-[#283548]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={handleDelete}
                disabled={deleting}
                className="px-4 py-2 rounded-lg text-xs font-medium text-white bg-red-600 hover:bg-red-500 disabled:opacity-60"
              >
                {deleting ? 'Deleting...' : 'Confirm Delete'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
