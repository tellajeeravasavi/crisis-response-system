import React from 'react';

export const StatusBadge = ({ status }) => {
  if (!status) return null;
  const s = String(status).toUpperCase();

  let className = 'badge ';
  if (['AVAILABLE', 'OPEN', 'OPERATIONAL', 'RESOLVED', 'COMPLETED'].includes(s)) {
    className += 'badge-available';
  } else if (['ASSIGNED', 'ACTIVE', 'IN_PROGRESS', 'RESPONSE_IN_PROGRESS', 'APPROVED'].includes(s)) {
    className += 'badge-assigned';
  } else if (['MAINTENANCE', 'LIMITED', 'ASSESSING', 'UNDER_REVIEW', 'RUNNING'].includes(s)) {
    className += 'badge-maintenance';
  } else if (['BLOCKED', 'CLOSED', 'CUT_OFF', 'CANCELLED', 'FAILED'].includes(s)) {
    className += 'badge-blocked';
  } else {
    className += 'badge-medium';
  }

  return <span className={className}>{s.replace(/_/g, ' ')}</span>;
};

export const SeverityBadge = ({ severity }) => {
  if (!severity) return null;
  const s = String(severity).toUpperCase();

  let className = 'badge ';
  if (s === 'CRITICAL') className += 'badge-critical';
  else if (s === 'HIGH') className += 'badge-high';
  else if (s === 'MEDIUM' || s === 'MODERATE') className += 'badge-medium';
  else className += 'badge-low';

  return <span className={className}>{s}</span>;
};
