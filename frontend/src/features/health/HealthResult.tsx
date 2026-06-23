import type { HealthState } from './types';

export function HealthResult({ health }: { health: HealthState }) {
  if (health.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        백엔드 상태 확인 중
      </div>
    );
  }

  if (health.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>백엔드 연결 실패</strong>
        <span>{health.message}</span>
      </div>
    );
  }

  return (
    <div className="result result-success">
      <strong>Backend status: {health.backendStatus}</strong>
      <span>{health.timestamp || 'timestamp 없음'}</span>
    </div>
  );
}
