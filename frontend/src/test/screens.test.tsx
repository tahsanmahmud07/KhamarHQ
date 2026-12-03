import React from 'react';
import { describe, expect, it } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { AuthProvider } from '../context/AuthContext';
import { FarmProvider } from '../context/FarmContext';
import { HealthGuidePage } from '../pages/HealthGuidePage';
import { DashboardPage } from '../pages/DashboardPage';

function renderWithProviders(ui: React.ReactElement) {
  localStorage.setItem('khamar_auth_token', 'mock-session-token');
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <FarmProvider>
          <MemoryRouter>{ui}</MemoryRouter>
        </FarmProvider>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

describe('HealthGuidePage and DashboardPage render tests', () => {
  it('shows the prominent red Call a veterinarian now banner and disclaimer for red-flag symptoms', async () => {
    renderWithProviders(<HealthGuidePage />);

    const bloatingCheckbox = await screen.findByLabelText(/bloating/i);
    fireEvent.click(bloatingCheckbox);

    const submitBtn = screen.getByRole('button', { name: /get guidance/i });
    fireEvent.click(submitBtn);

    await waitFor(() => {
      expect(screen.getByText(/Call a veterinarian now/i)).toBeTruthy();
    });
    expect(screen.getByText(/not a diagnosis/i)).toBeTruthy();
  });

  it('renders DashboardPage metrics and due reminders from API', async () => {
    renderWithProviders(<DashboardPage />);

    expect(await screen.findByText('Shobuj Bangla Dairy')).toBeTruthy();
    expect(await screen.findByText(/Due Today & Tomorrow/i)).toBeTruthy();
    expect(await screen.findByText(/Review your startup budget/i)).toBeTruthy();
  });
});
