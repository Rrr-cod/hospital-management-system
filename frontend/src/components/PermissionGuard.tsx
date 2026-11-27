import type { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';
import { Result } from 'antd';
import { useAuthStore } from '../store/authStore';

interface PermissionGuardProps {
  permission?: string;
  children: ReactNode;
}

export function PermissionGuard({ permission, children }: PermissionGuardProps) {
  const user = useAuthStore((s) => s.user);
  const hasPermission = useAuthStore((s) => s.hasPermission);

  if (!user) {
    return <Navigate to="/login" replace />;
  }

  if (permission && !hasPermission(permission)) {
    return (
      <Result
        status="403"
        title="403"
        subTitle="You do not have permission to access this module."
      />
    );
  }

  return <>{children}</>;
}
