export type ApiResponse<T> = {
  success: boolean;
  data: T | null;
  error: {
    code: string;
    message: string;
    fieldErrors?: {
      field: string;
      message: string;
    }[];
  } | null;
};

export class ApiRequestError extends Error {
  readonly status: number;
  readonly errorBody: ApiResponse<unknown>['error'];

  constructor(status: number, message: string, errorBody: ApiResponse<unknown>['error'] = null) {
    super(message);
    this.name = 'ApiRequestError';
    this.status = status;
    this.errorBody = errorBody;
  }
}
