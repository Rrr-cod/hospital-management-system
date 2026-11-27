export interface BranchAccess {
  branchPublicId: string;
  branchCode: string;
  branchName: string;
  defaultBranch: boolean;
  roles: string[];
}

export interface UserProfile {
  publicId: string;
  orgPublicId: string;
  orgCode: string;
  orgName: string;
  username: string;
  fullName: string;
  preferredLocale: 'en' | 'hi' | 'mr';
  mfaEnabled: boolean;
  permissions: string[];
  branches: BranchAccess[];
}

export interface AuthResponse {
  status: 'AUTHENTICATED' | 'MFA_REQUIRED';
  accessToken: string | null;
  expiresInSeconds: number;
  challengeToken: string | null;
  mfaMethod: string | null;
  user: UserProfile | null;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export interface UserSummary {
  publicId: string;
  username: string;
  fullName: string;
  emailMasked: string;
  phoneMasked: string;
  status: 'ACTIVE' | 'LOCKED' | 'DISABLED' | 'PENDING_VERIFICATION';
  mfaEnabled: boolean;
  preferredLocale: string;
  lastLoginAt: string | null;
  branches: BranchAccess[];
}
