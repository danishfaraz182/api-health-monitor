import React from 'react';

export default function StatCard({ title, value, subtitle, icon: Icon, accentClass = 'text-slate-100', borderClass = 'border-[#222d40]' }) {
  return (
    <div className={`bg-[#111827] border ${borderClass} rounded-xl p-4 shadow-sm`}>
      <div className="flex items-center justify-between mb-2">
        <span className="text-xs font-medium text-slate-400 uppercase tracking-wider">{title}</span>
        {Icon && <Icon className={`h-4 w-4 ${accentClass}`} />}
      </div>
      <div className={`text-2xl font-semibold tracking-tight ${accentClass}`}>{value}</div>
      {subtitle && <p className="text-xs text-slate-500 mt-1">{subtitle}</p>}
    </div>
  );
}
