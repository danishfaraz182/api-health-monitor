import React from 'react';
import { getHealthBadgeStyle, getIncidentStatusStyle, getSeverityStyle } from '../utils/formatters';

export function HealthBadge({ status }) {
  const style = getHealthBadgeStyle(status);
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-medium border ${style.bg}`}>
      <span className={`h-1.5 w-1.5 rounded-full ${style.dot}`} />
      {style.label}
    </span>
  );
}

export function SeverityBadge({ severity }) {
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium border ${getSeverityStyle(severity)}`}>
      {severity}
    </span>
  );
}

export function IncidentStatusBadge({ status }) {
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium border ${getIncidentStatusStyle(status)}`}>
      {status}
    </span>
  );
}
