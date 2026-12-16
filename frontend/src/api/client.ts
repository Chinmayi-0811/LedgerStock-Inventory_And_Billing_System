import axios, { AxiosError } from 'axios';
import type { ApiErrorPayload } from '../types/api';

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api';

// Keep JWT solely in JS memory to protect against XSS token harvesting
let accessTokenInMemory: string | null = null;
let onUnauthorizedCallback: (() => void) | null = null;

export function setAuthToken(token: string | null): void {
  accessTokenInMemory = token;
}

export function getAuthToken(): string | null {
  return accessTokenInMemory;
}

export function registerUnauthorizedHandler(handler: () => void): void {
  onUnauthorizedCallback = handler;
}

export const apiClient = axios.create({
  baseURL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  if (accessTokenInMemory) {
    config.headers.Authorization = `Bearer ${accessTokenInMemory}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiErrorPayload>) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';
    const isAuthEndpoint =
      requestUrl.includes('/auth/login') ||
      requestUrl.includes('/auth/register') ||
      requestUrl.includes('/auth/bootstrap');

    if (status === 401 && !isAuthEndpoint) {
      accessTokenInMemory = null;
      if (onUnauthorizedCallback) {
        onUnauthorizedCallback();
      }
    }
    return Promise.reject(error);
  }
);

/**
 * Extracts a clean, user-facing error message from an Axios/Spring Boot error response.
 */
export function extractApiError(error: unknown, fallback = 'Request failed. Please try again.'): string {
  if (axios.isAxiosError(error)) {
    const axiosErr = error as AxiosError<ApiErrorPayload>;
    if (!axiosErr.response) {
      return 'Cannot reach the Spring Boot backend server. Ensure the backend is running on port 8084.';
    }
    const data = axiosErr.response.data;
    if (data && typeof data === 'object') {
      if (data.message) {
        return data.message;
      }
      if (data.fieldErrors) {
        const firstFieldMsg = Object.values(data.fieldErrors)[0];
        if (firstFieldMsg) return firstFieldMsg;
      }
    }
    if (axiosErr.response.status === 404 && !data?.message) {
      return 'API endpoint not found. Ensure the Spring Boot backend is running on port 8084.';
    }
    if (axiosErr.response.status >= 500 && (!data || typeof data !== 'object' || !data.message)) {
      return 'Spring Boot backend is not reachable on port 8084. Start the backend with "mvn spring-boot:run" or "docker compose up --build".';
    }
    return `Server returned HTTP ${axiosErr.response.status}.`;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return fallback;
}

