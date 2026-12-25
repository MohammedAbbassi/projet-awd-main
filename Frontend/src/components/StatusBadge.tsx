import React from 'react';

function resolveTone(value: string): string {
  const v = (value || '').toUpperCase();
  if (['ACTIVE', 'PUBLISHED', 'CONNECTED', 'UP', 'CLOSED', 'ROLE_ADMIN'].includes(v)) {
    return 'tone-success';
  }
  if (
    ['COMPLETED', 'PUBLISHING', 'SCHEDULED', 'HALF_OPEN', 'ROLE_SELLER', 'ROLE_USER'].includes(v)
  ) {
    return 'tone-info';
  }
  if (['PAUSED', 'PENDING', 'WARNING'].includes(v)) {
    return 'tone-warning';
  }
  if (['FAILED', 'CANCELLED', 'DISCONNECTED', 'DOWN', 'OPEN'].includes(v)) {
    return 'tone-danger';
  }
  return 'tone-neutral';
}

export function StatusBadge({ value }: { value: string }) {
  return <span className={`badge ${resolveTone(value)}`}>{value}</span>;
}
