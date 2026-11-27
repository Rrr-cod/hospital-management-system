import '@testing-library/jest-dom/vitest';
import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import '../../i18n';
import { LoginPage } from './LoginPage';

describe('LoginPage', () => {
  it('renders hospital sign-in form fields', () => {
    render(
      <MemoryRouter>
        <LoginPage />
      </MemoryRouter>
    );

    expect(screen.getByText('Hospital Staff Sign In')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('SAHYADRI')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('admin')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Sign In' })).toBeInTheDocument();
    expect(screen.getByText('Open Patient Self-Service Portal →')).toBeInTheDocument();
  });
});
