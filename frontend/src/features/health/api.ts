import { fetchJson } from '../../shared/api/client';
import type { HealthState } from './types';

export async function fetchHealth(): Promise<HealthState> {
  try {
    const response = await fetchJson<{ status?: string; timestamp?: string }>('/api/health');
    const healthData = response.data;

    return {
      status: 'success',
      backendStatus: healthData?.status ?? 'UNKNOWN',
      timestamp: healthData?.timestamp ?? '',
    };
  } catch (error) {
    return {
      status: 'error',
      message: error instanceof Error ? error.message : 'Health check failed',
    };
  }
}
