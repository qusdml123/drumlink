import { useEffect, useState } from 'react';

type HealthState =
  | { status: 'loading' }
  | { status: 'success'; backendStatus: string; timestamp: string }
  | { status: 'error'; message: string };

async function fetchHealth(): Promise<HealthState> {
  try {
    const response = await fetch('/api/health');

    if (!response.ok) {
      return {
        status: 'error',
        message: `Health check failed with status ${response.status}`,
      };
    }

    const data = (await response.json()) as {
      data?: {
        status?: string;
        timestamp?: string;
      };
      status?: string;
      timestamp?: string;
    };
    const healthData = data.data ?? data;

    return {
      status: 'success',
      backendStatus: healthData.status ?? 'UNKNOWN',
      timestamp: healthData.timestamp ?? '',
    };
  } catch (error) {
    return {
      status: 'error',
      message: error instanceof Error ? error.message : 'Health check failed',
    };
  }
}

export default function App() {
  const [health, setHealth] = useState<HealthState>({ status: 'loading' });

  useEffect(() => {
    void fetchHealth().then(setHealth);
  }, []);

  return (
    <main className="app-shell">
      <section className="status-panel" aria-labelledby="page-title">
        <div>
          <p className="eyebrow">DrumLink MVP</p>
          <h1 id="page-title">Backend health check</h1>
          <p className="summary">
            This first frontend slice verifies that the React app can reach the
            Spring Boot API through the relative <code>/api</code> path.
          </p>
        </div>

        <HealthResult health={health} />
      </section>
    </main>
  );
}

function HealthResult({ health }: { health: HealthState }) {
  if (health.status === 'loading') {
    return (
      <div className="result result-loading" role="status">
        <span className="indicator" />
        Checking backend...
      </div>
    );
  }

  if (health.status === 'error') {
    return (
      <div className="result result-error" role="alert">
        <strong>Backend unavailable</strong>
        <span>{health.message}</span>
      </div>
    );
  }

  return (
    <div className="result result-success">
      <strong>Backend status: {health.backendStatus}</strong>
      <span>{health.timestamp || 'No timestamp returned'}</span>
    </div>
  );
}
