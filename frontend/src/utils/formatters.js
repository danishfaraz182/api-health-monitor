export function formatDateTime(isoString) {
  if (!isoString) return 'Never';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return 'Never';
  return date.toLocaleString(undefined, {
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

export function formatShortTime(isoString) {
  if (!isoString) return '';
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) return '';
  return date.toLocaleTimeString(undefined, {
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatNumber(val, digits = 1) {
  if (val === null || val === undefined || Number.isNaN(Number(val))) return '0';
  return Number(val).toFixed(digits);
}

export function getHealthBadgeStyle(status) {
  switch (status) {
    case 'HEALTHY':
      return {
        bg: 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30',
        dot: 'bg-emerald-400',
        label: 'HEALTHY',
      };
    case 'LOW_RISK':
      return {
        bg: 'bg-yellow-500/15 text-yellow-300 border-yellow-500/30',
        dot: 'bg-yellow-400',
        label: 'LOW RISK',
      };
    case 'MEDIUM_RISK':
      return {
        bg: 'bg-yellow-500/20 text-yellow-400 border-yellow-500/40',
        dot: 'bg-yellow-400',
        label: 'MEDIUM RISK',
      };
    case 'HIGH_RISK':
      return {
        bg: 'bg-orange-500/15 text-orange-400 border-orange-500/35',
        dot: 'bg-orange-400',
        label: 'HIGH RISK',
      };
    case 'CRITICAL':
      return {
        bg: 'bg-red-500/15 text-red-400 border-red-500/35',
        dot: 'bg-red-500',
        label: 'CRITICAL',
      };
    case 'DOWN':
      return {
        bg: 'bg-red-600/25 text-red-300 border-red-500/50',
        dot: 'bg-red-500',
        label: 'DOWN',
      };
    default:
      return {
        bg: 'bg-slate-700/40 text-slate-300 border-slate-600/40',
        dot: 'bg-slate-400',
        label: status || 'UNKNOWN',
      };
  }
}

export function getSeverityStyle(severity) {
  switch (severity) {
    case 'CRITICAL':
      return 'bg-red-500/15 text-red-400 border-red-500/35';
    case 'HIGH':
      return 'bg-orange-500/15 text-orange-400 border-orange-500/35';
    case 'MEDIUM':
      return 'bg-yellow-500/15 text-yellow-300 border-yellow-500/35';
    case 'LOW':
    default:
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
  }
}

export function getIncidentStatusStyle(status) {
  switch (status) {
    case 'OPEN':
      return 'bg-red-500/15 text-red-400 border-red-500/30';
    case 'INVESTIGATING':
      return 'bg-amber-500/15 text-amber-300 border-amber-500/30';
    case 'RESOLVED':
      return 'bg-emerald-500/15 text-emerald-400 border-emerald-500/30';
    default:
      return 'bg-slate-700/40 text-slate-300 border-slate-600/40';
  }
}

export function getRiskBarColor(score) {
  if (score >= 90) return 'bg-red-500';
  if (score >= 70) return 'bg-orange-500';
  if (score >= 30) return 'bg-yellow-500';
  return 'bg-emerald-500';
}

export function extractApiError(error, fallback = 'An unexpected error occurred') {
  const data = error?.response?.data;
  if (!data) return error?.message || fallback;
  if (data.validationErrors && typeof data.validationErrors === 'object') {
    const messages = Object.values(data.validationErrors);
    if (messages.length > 0) return messages.join(' • ');
  }
  return data.message || fallback;
}
