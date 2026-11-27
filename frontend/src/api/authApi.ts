import { apiClient } from './client';
import type { AuthResponse, PageResponse, UserSummary } from '../types/auth';

export interface LoginPayload {
  orgCode: string;
  username: string;
  password: string;
}

export interface VerifyMfaPayload {
  challengeToken: string;
  code: string;
}

export interface CreateUserPayload {
  username: string;
  email: string;
  phone: string;
  password: string;
  fullName: string;
  preferredLocale: 'en' | 'hi' | 'mr';
  branchRoles: Array<{
    branchPublicId: string;
    roleCode: string;
    defaultBranch: boolean;
  }>;
}

export const authApi = {
  login: async (payload: LoginPayload): Promise<AuthResponse> => {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  verifyMfa: async (payload: VerifyMfaPayload): Promise<AuthResponse> => {
    const { data } = await apiClient.post<AuthResponse>('/auth/2fa/verify', payload);
    return data;
  },

  refresh: async (): Promise<AuthResponse> => {
    const { data } = await apiClient.post<AuthResponse>('/auth/refresh', {});
    return data;
  },

  logout: async (): Promise<void> => {
    await apiClient.post('/auth/logout', {});
  },

  setupTotp: async (): Promise<{ secret: string; qrCodeDataUri: string }> => {
    const { data } = await apiClient.post('/auth/2fa/setup');
    return data;
  },

  confirmTotp: async (code: string): Promise<void> => {
    await apiClient.post('/auth/2fa/confirm', { code });
  },

  listUsers: async (page = 0, size = 20): Promise<PageResponse<UserSummary>> => {
    const { data } = await apiClient.get<PageResponse<UserSummary>>('/users', {
      params: { page, size },
    });
    return data;
  },

  createUser: async (payload: CreateUserPayload): Promise<UserSummary> => {
    const { data } = await apiClient.post<UserSummary>('/users', payload);
    return data;
  },

  updateUserStatus: async (publicId: string, status: UserSummary['status']): Promise<void> => {
    await apiClient.patch(`/users/${publicId}/status`, { status });
  },
};
