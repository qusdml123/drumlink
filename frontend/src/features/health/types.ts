export type HealthState =
  | { status: 'loading' }
  | { status: 'success'; backendStatus: string; timestamp: string }
  | { status: 'error'; message: string };
